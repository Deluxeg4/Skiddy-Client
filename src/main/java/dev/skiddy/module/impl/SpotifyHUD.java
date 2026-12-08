package dev.skiddy.module.impl;

import dev.skiddy.music.MediaAction;
import dev.skiddy.music.MediaArtwork;
import dev.skiddy.music.MediaListener;
import dev.skiddy.music.MediaSnapshot;
import dev.skiddy.music.MediaSource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.MinecraftClient;

public class SpotifyHUD {
   private static final long POSITION_POLL_INTERVAL_MS = TimeUnit.SECONDS.toNanos(2L);
   private static final long POLL_INTERVAL_MS = TimeUnit.SECONDS.toNanos(15L);
   private final MediaListener listener;
   private static boolean MAC;
   private static boolean UNIX;
   private static boolean osDetected;
   private volatile Process process;
   private volatile Thread readerThread;
   private volatile MediaSource source;
   private volatile long startedAt;
   private volatile long lastPoll;
   private volatile long lastPositionPoll;

   public SpotifyHUD(MediaListener listener) {
      this.listener = listener;
   }

   private static void detectOs() {
      if (!osDetected) {
         osDetected = true;
         String osName = System.getProperty("os.name", "").toLowerCase();
         MAC = osName.contains("mac") || osName.contains("darwin");
         UNIX = osName.contains("linux") || osName.contains("nix") || osName.contains("nux") || osName.contains("aix");
      }
   }

   public void start(MediaSource source) {
      detectOs();
      this.stop();
      this.source = source;
      long generation = ++this.lastPositionPoll;
      this.lastPoll = System.nanoTime() + POSITION_POLL_INTERVAL_MS;
      Thread thread = new Thread(() -> this.runProcess(source, generation), "Skiddy-MediaSource");
      thread.setDaemon(true);
      this.readerThread = thread;
      thread.start();
   }

   public void ensureRunning(MediaSource source) {
      Thread thread = this.readerThread;
      Process process = this.process;
      long now = System.nanoTime();
      boolean overdue = process != null && process.isAlive() && now - this.startedAt > POLL_INTERVAL_MS;
      if (this.source != source || thread == null || !thread.isAlive() || overdue) {
         if (now >= this.lastPoll) {
            this.start(source);
         }
      }
   }

   public void stop() {
      this.lastPositionPoll++;
      Process process = this.process;
      this.process = null;
      if (process != null) {
         process.destroyForcibly();
      }

      Thread thread = this.readerThread;
      this.readerThread = null;
      if (thread != null) {
         thread.interrupt();
      }
   }

   public void control(MediaAction action) {
      MediaSource source = this.source;
      if (source != null) {
         CompletableFuture.runAsync(() -> runCommand(source, action));
      }
   }

   private void runProcess(MediaSource source, long generation) {
      Process process = null;

      try {
         ProcessBuilder builder = this.createProcess(source);
         if (builder == null) {
            this.clearMedia(generation);
            return;
         }

         builder.redirectErrorStream(true);
         process = builder.start();
         if (generation == this.lastPositionPoll) {
            this.process = process;
            this.startedAt = System.nanoTime();
            this.readOutput(process, generation);
            return;
         }
      } catch (Exception exception) {
         this.clearMedia(generation);
         return;
      } finally {
         if (process != null) {
            process.destroyForcibly();
         }

         if (generation == this.lastPositionPoll) {
            this.process = null;
         }
      }
   }

   private ProcessBuilder createProcess(MediaSource source) {
      if (MAC) {
         return source == MediaSource.Spotify ? new ProcessBuilder("osascript", "-l", "JavaScript", "-e", macScript()) : null;
      } else if (UNIX) {
         return source == MediaSource.Spotify
            ? new ProcessBuilder(
               "playerctl",
               "--follow",
               "-p",
               "spotify",
               "metadata",
               "--format",
               "SMTC|{{artist}} - {{title}}|{{position / 1000}}|{{mpris:length / 1000}}|{{status}}"
            )
            : null;
      } else {
         return new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", windowsScript(source));
      }
   }

   private void readOutput(Process process, long generation) throws Exception {
      String line;
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
         while ((line = reader.readLine()) != null && generation == this.lastPositionPoll && this.process == process) {
            this.handleLine(stripToMarker(line), generation);
         }
      }
   }

   private void handleLine(String line, long generation) {
      if (!line.isEmpty()) {
         long wallClock = System.currentTimeMillis();
         long now = System.nanoTime();
         this.startedAt = now;
         if (line.startsWith("ART|")) {
            try {
               MediaArtwork artwork = MediaArtwork.parse(line);
               this.runOnClient(generation, () -> this.listener.onArtwork(artwork));
            } catch (RuntimeException var9) {
            }
         } else if (line.equals("NONE")) {
            this.clearMedia(generation);
         } else {
            try {
               MediaSnapshot snapshot = line.startsWith("MEDIA|") ? MediaSnapshot.parse(line) : parseSnapshot(line, wallClock);
               this.runOnClient(generation, () -> this.listener.onTrack(snapshot, wallClock, now));
            } catch (RuntimeException var10) {
            }
         }
      }
   }

   private void clearMedia(long generation) {
      this.runOnClient(generation, this.listener::onClear);
   }

   private void runOnClient(long generation, Runnable task) {
      MinecraftClient.getInstance().execute(() -> {
         if (generation == this.lastPositionPoll) {
            task.run();
         }
      });
   }

   private static MediaSnapshot parseSnapshot(String line, long wallClock) {
      String title = line;
      long position = -1L;
      long duration = 0L;
      boolean playing = true;
      boolean smtc = line.startsWith("SMTC|");
      if (smtc) {
         String[] parts = line.split("\\|", 5);
         if (parts.length != 5) {
            throw new IllegalArgumentException("Invalid media snapshot");
         }

         title = parts[1];
         position = Math.round(Double.parseDouble(parts[2]));
         duration = Math.round(Double.parseDouble(parts[3]));
         playing = "Playing".equalsIgnoreCase(parts[4]) || "4".equals(parts[4]);
      }

      String text = !smtc && line.startsWith("TITLE|") ? line.substring(6) : title;
      String[] artistAndTitle = text.split(" - ", 2);
      if (artistAndTitle.length == 2 && !artistAndTitle[1].isBlank()) {
         return new MediaSnapshot(artistAndTitle[1].strip(), artistAndTitle[0].strip(), "", position, duration, playing, 1.0, wallClock, wallClock);
      } else {
         throw new IllegalArgumentException("Missing media title");
      }
   }

   private static String stripToMarker(String line) {
      String stripped = line.strip();
      int index = indexOfMarker(stripped);
      return index > 0 ? stripped.substring(index) : stripped;
   }

   private static int indexOfMarker(String text) {
      int best = Integer.MAX_VALUE;
      String[] markers = new String[]{"MEDIA|", "ART|", "SMTC|", "TITLE|", "NONE"};

      for (int i = 0; i < markers.length; i++) {
         int index = text.indexOf(markers[i]);
         if (index >= 0 && index < best) {
            best = index;
         }
      }

      return best != Integer.MAX_VALUE ? best : -1;
   }

   private static String findSessionScript(boolean soundCloud) {
      return "$s = $null; foreach ($sess in $mgr.GetSessions()) { if ($sess.SourceAppUserModelId -like '*"
         + (soundCloud ? "soundcloud" : "spotify")
         + "*') { $s = $sess; break } }";
   }

   private static String windowsScript(MediaSource source) {
      boolean soundCloud = source == MediaSource.SoundCloud;
      String mediaScript = "if ($s) { $mp = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]); if ($mp.Title) { $tl = $s.GetTimelineProperties(); $pi = $s.GetPlaybackInfo(); $rate = 1.0; if ($null -ne $pi.PlaybackRate) { $rate = [double]$pi.PlaybackRate }; $r = 'MEDIA|' + (@{ title=[string]$mp.Title; artist=[string]$mp.Artist; album=[string]$mp.AlbumTitle; position=[long]$tl.Position.TotalMilliseconds; duration=[long]$tl.EndTime.TotalMilliseconds; playing=([string]$pi.PlaybackStatus -eq 'Playing'); rate=$rate; updatedAt=$tl.LastUpdatedTime.ToUnixTimeMilliseconds(); sampledAt=[DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() } | ConvertTo-Json -Compress) } }";
      String titleFallback = soundCloud
         ? ""
         : " if ($r -eq '') { $t = (Get-Process spotify -EA SilentlyContinue | Where-Object {$_.MainWindowTitle -match ' - '}).MainWindowTitle; if ($t) { $r = 'TITLE|' + $t } }";
      return "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; Add-Type -AssemblyName System.Runtime.WindowsRuntime; $asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]; function Await($WinRtTask, $ResultType) { $asTask = $asTaskGeneric.MakeGenericMethod($ResultType); $netTask = $asTask.Invoke($null, @($WinRtTask)); if (-not $netTask.Wait(5000)) { throw 'Media request timeout' }; $netTask.Result }; [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime] | Out-Null; $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]); $artKey = ''; $artAttemptKey = ''; $artRetry = 0L; while ($true) { $r = ''; try { "
         + findSessionScript(soundCloud)
         + " "
         + mediaScript
         + titleFallback
         + " } catch { }; if ($r -ne '') { Write-Output $r } else { Write-Output 'NONE' }; [Console]::Out.Flush(); "
         + artworkScript()
         + "Start-Sleep -Milliseconds 250 }";
   }

   private static String artworkScript() {
      return "if ($r.StartsWith('MEDIA|')) { $key = (@([string]$mp.Title,[string]$mp.Artist,[string]$mp.AlbumTitle) | ConvertTo-Json -Compress); if ($key -ne $artAttemptKey) { $artAttemptKey = $key; $artRetry = 0L }; $now = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds(); if ($key -ne $artKey -and $now -ge $artRetry) { $artRetry = $now + 10000; $stream = $null; $reader = $null; try { if ($null -ne $mp.Thumbnail) { $stream = Await ($mp.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType]); $adapter = [System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1 }; $stream = $adapter.Invoke($null, @($stream)); if ($stream.Length -gt 0 -and $stream.Length -le 2097152) { $reader = [IO.BinaryReader]::new($stream); $bytes = $reader.ReadBytes([int]$stream.Length); if ($bytes.Length -eq $stream.Length) { Write-Output ('ART|' + (@{ title=[string]$mp.Title; artist=[string]$mp.Artist; album=[string]$mp.AlbumTitle; data=[Convert]::ToBase64String($bytes) } | ConvertTo-Json -Compress)); [Console]::Out.Flush(); $artKey = $key } } } } catch { } finally { if ($null -ne $reader) { $reader.Dispose() }; if ($stream -is [IO.Stream]) { $stream.Dispose() } } } } else { $artKey = ''; $artRetry = 0L }; ";
   }

   private static String macScript() {
      return "ObjC.import('Foundation'); const app=Application('Spotify'); while(true){try{if(app.running()&&app.playerState()!=='stopped'){const track=app.currentTrack;const now=Date.now();console.log('MEDIA|'+JSON.stringify({title:track.name(),artist:track.artist(),album:track.album(),position:Math.round(app.playerPosition()*1000),duration:track.duration(),playing:app.playerState()==='playing',rate:1,updatedAt:now,sampledAt:now}));}else{console.log('NONE');}}catch(error){console.log('NONE');}$.NSThread.sleepForTimeInterval(0.25);}";
   }

   private static void runCommand(MediaSource source, MediaAction action) {
      detectOs();

      try {
         ProcessBuilder builder;
         if (MAC && source == MediaSource.Spotify) {
            String command = switch (action) {
               case Previous -> "previous track";
               case PlayPause -> "playpause";
               case Next -> "next track";
            };
            builder = new ProcessBuilder("osascript", "-e", "tell application \"Spotify\" to " + command);
         } else if (UNIX && source == MediaSource.Spotify) {
            String command = switch (action) {
               case Previous -> "previous";
               case PlayPause -> "play-pause";
               case Next -> "next";
            };
            builder = new ProcessBuilder("playerctl", "-p", "spotify", command);
         } else {
            if (MAC || UNIX) {
               return;
            }
            String call = switch (action) {
               case Previous -> "$s.TrySkipPreviousAsync()";
               case PlayPause -> "$s.TryTogglePlayPauseAsync()";
               case Next -> "$s.TrySkipNextAsync()";
            };
            StringBuilder script = new StringBuilder();
            script.append(
               "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; Add-Type -AssemblyName System.Runtime.WindowsRuntime; $asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]; function Await($WinRtTask, $ResultType) { $asTask = $asTaskGeneric.MakeGenericMethod($ResultType); $netTask = $asTask.Invoke($null, @($WinRtTask)); if (-not $netTask.Wait(5000)) { throw 'Media request timeout' }; $netTask.Result }; [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime] | Out-Null; $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]); "
            );
            script.append(findSessionScript(source == MediaSource.SoundCloud)).append(" if ($s) { Await (").append(call).append(") ([bool]) | Out-Null }");
            builder = new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", script.toString());
         }

         builder.redirectErrorStream(true);
         Process process = builder.start();
         process.waitFor(4L, TimeUnit.SECONDS);
         process.destroyForcibly();
      } catch (Exception var5) {
      }
   }
}
