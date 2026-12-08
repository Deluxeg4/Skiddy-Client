package dev.skiddy.music.mp3;

import java.util.Enumeration;
import java.util.Hashtable;

public class FactoryRegistry extends AudioDeviceFactory {
   private static FactoryRegistry factoryRegistry = null;
   public Hashtable<Class<?>, AudioDeviceFactory> factories = new Hashtable<>();

   public static synchronized FactoryRegistry systemRegistry() {
      if (factoryRegistry == null) {
         factoryRegistry = new FactoryRegistry();
         factoryRegistry.registerDefaultFactories();
      }

      return factoryRegistry;
   }

   public void addFactory(AudioDeviceFactory audioDeviceFactory) {
      this.factories.put(audioDeviceFactory.getClass(), audioDeviceFactory);
   }

   public void removeFactoryType(Class<?> clazz) {
      this.factories.remove(clazz);
   }

   public void removeFactory(AudioDeviceFactory audioDeviceFactory) {
      this.factories.remove(audioDeviceFactory.getClass());
   }

   @Override
   public AudioDevice createAudioDevice() throws JavaLayerException {
      AudioDevice audioDevice = null;
      AudioDeviceFactory[] factoriesPriority = this.getFactoriesPriority();
      if (factoriesPriority == null) {
         throw new JavaLayerException(this + ": no factories registered");
      }

      for (int i = 0; audioDevice == null && i < factoriesPriority.length; i++) {
         try {
            audioDevice = factoriesPriority[i].createAudioDevice();
         } catch (JavaLayerException var5) {
         }
      }

      return audioDevice;
   }

   public AudioDeviceFactory[] getFactoriesPriority() {
      AudioDeviceFactory[] audioDeviceFactorys = null;
      synchronized (this.factories) {
         int size = this.factories.size();
         if (size != 0) {
            audioDeviceFactorys = new AudioDeviceFactory[size];
            int index = 0;
            Enumeration<AudioDeviceFactory> enumeration = this.factories.elements();

            while (enumeration.hasMoreElements()) {
               AudioDeviceFactory audioDeviceFactory = enumeration.nextElement();
               audioDeviceFactorys[index++] = audioDeviceFactory;
            }
         }

         return audioDeviceFactorys;
      }
   }

   public void registerDefaultFactories() {
      this.addFactory(new JavaSoundAudioDeviceFactory());
   }
}
