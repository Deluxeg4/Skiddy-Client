package dev.skiddy.music.mp3;

public abstract class AudioDeviceFactory {
   public abstract AudioDevice createAudioDevice() throws JavaLayerException;

   public AudioDevice instantiate(ClassLoader classLoader, String name) throws ClassNotFoundException, IllegalAccessException, InstantiationException {
      Class<?> clazz = classLoader == null ? Class.forName(name) : classLoader.loadClass(name);
      return (AudioDevice)clazz.newInstance();
   }
}
