package dev.skiddy.module.impl;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.ClientTickEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.RadioStation;
import dev.skiddy.music.mp3.AdvancedPlayer;
import dev.skiddy.music.mp3.FactoryRegistry;
import dev.skiddy.music.mp3.JavaLayerException;
import dev.skiddy.music.radio.ChannelInputStream;
import dev.skiddy.music.radio.RadioChannel;
import dev.skiddy.music.radio.RadioPlaybackListener;
import dev.skiddy.net.TlsConnection;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class Radio extends Module {
   public NumberSetting volume;
   public EnumSetting<RadioStation> station;
   private volatile AdvancedPlayer advancedPlayer;
   private RadioStation currentStation;
   private int currentVolume;
   private volatile RadioChannel radioChannel;
   public volatile boolean stopped = false;
   private volatile boolean connecting = false;
   private volatile int generation;

   @Override
   public void init() {
      this.setModuleInfo(250, -1, ModuleCategory.CLIENT);
      this.volume = new NumberSetting(20, 0.0, 100.0, 50.0, 1.0);
      this.station = new EnumSetting<>(170, RadioStation.CMRadio, RadioStation.class);
      Setting[] settings = new Setting[]{this.volume, this.station};
      this.addSettings(settings);
   }

   @Override
   public void onEnable() {
      this.stopped = false;
      this.start();
   }

   @Override
   public void onDisable() {
      this.stopped = true;
      this.stopPlayback();
   }

   public void start() {
      if (!this.stopped) {
         if (!this.connecting) {
            String requestText = SkiddyClient.streamToken;
            if (requestText != null) {
               this.stopPlayback();
               RadioStation selected = this.station.getValue();
               int volume = this.volume.getInt();
               this.currentVolume = volume;
               this.currentStation = selected;
               this.connecting = true;
               int generation = this.generation;
               CompletableFuture.runAsync(() -> this.stream(requestText, selected, volume, generation));
            }
         }
      }
   }

   public static void awaitIo(SelectionKey selectionKey, TlsConnection tls, long deadline) throws IOException {
      long remaining = deadline - System.nanoTime();
      if (remaining <= 0L) {
         throw new IOException("Radio stalled");
      }

      tls.flush();
      boolean wantsWrite = tls.hasPendingWrites();
      selectionKey.interestOps(wantsWrite ? 4 : 1);
      selectionKey.selector().select(Math.max(1L, TimeUnit.NANOSECONDS.toMillis(remaining)));
      selectionKey.selector().selectedKeys().clear();
   }

   private void restart() {
      this.stopPlayback();
      this.start();
   }

   @Subscribe
   public void onClientTick(ClientTickEvent event) {
      if (this.isEnabled()) {
         if (this.currentStation != this.station.getValue()) {
            this.restart();
         } else if (this.currentVolume != this.volume.getValue()) {
            this.currentVolume = this.volume.getInt();
            if (this.radioChannel != null) {
               this.radioChannel.setVolume(this.volume.getInt() / 100.0F);
            }
         }
      }
   }

   private void stopPlayback() {
      this.generation++;
      AdvancedPlayer player = this.advancedPlayer;
      this.advancedPlayer = null;
      this.radioChannel = null;
      if (player != null) {
         try {
            player.close();
         } catch (Exception var3) {
         }
      }
   }

   private void stream(String requestText, RadioStation radioStation, int volume, int generation) {
      AdvancedPlayer player = null;
      SocketChannel channel = null;
      Selector selector = null;

      try {
         channel = SocketChannel.open(new InetSocketAddress("162.19.224.212", 3031));
         TlsConnection tls = new TlsConnection();
         tls.init(channel, TlsConnection.createClientSSLEngine("3f7a03ec2bb28bdcf08a05ac44d88a9c7e5373bfbbb074c2b0046874c5d14b5c"));
         selector = Selector.open();
         SelectionKey selectionKey = channel.register(selector, 1);
         long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30L);

         while (!tls.handshake()) {
            awaitIo(selectionKey, tls, deadline);
         }

         byte[] text = requestText.getBytes(StandardCharsets.US_ASCII);
         ByteBuffer request = ByteBuffer.allocate(text.length + 3);
         request.put((byte)1).put((byte)text.length).put(text).put((byte)radioStation.ordinal()).flip();
         tls.write(request);

         while (true) {
            if (request.hasRemaining()) {
               awaitIo(selectionKey, tls, deadline);
            } else {
               if (!tls.hasPendingWrites()) {
                  ByteBuffer response = ByteBuffer.allocate(8192);

                  while (true) {
                     int read = tls.read(response);
                     if (read != 0) {
                        if (read < 0) {
                           throw new IOException("Radio refused");
                        }

                        response.flip();
                        RadioChannel audio = new RadioChannel(FactoryRegistry.systemRegistry().createAudioDevice());
                        audio.setVolume(volume / 100.0F);
                        player = new AdvancedPlayer(new ChannelInputStream(this, response, tls, selectionKey), audio);
                        if (this.stopped || !this.isEnabled()) {
                           player.close();
                           this.connecting = false;
                           return;
                        }

                        player.setPlaybackListener(new RadioPlaybackListener(this));
                        this.radioChannel = audio;
                        this.advancedPlayer = player;
                        this.connecting = false;
                        player.play();
                        this.connecting = false;
                        return;
                     }

                     awaitIo(selectionKey, tls, deadline);
                  }
               }

               awaitIo(selectionKey, tls, deadline);
            }

            tls.write(request);
         }
      } catch (IOException | JavaLayerException | GeneralSecurityException exception) {
         try {
            if (player != null) {
               try {
                  player.close();
               } catch (Exception var17) {
               }
            }

            try {
               if (selector != null) {
                  selector.close();
               }

               if (channel != null) {
                  channel.close();
               }
            } catch (IOException var16) {
            }

            if (!this.stopped && generation == this.generation) {
               SkiddyClient.clearStreamToken();
               System.out.println("[Radio] Connection/playback error");
               this.stopped = true;
               this.setEnabled(false);
            }
         } catch (Throwable throwable) {
            this.connecting = false;
            throw throwable;
         }

         this.connecting = false;
      } catch (Throwable throwable) {
         this.connecting = false;
         throw throwable;
      }
   }
}
