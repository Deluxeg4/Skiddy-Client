package dev.skiddy.music.mp3;

public class JavaSoundAudioDeviceFactory extends AudioDeviceFactory {
   private boolean tested = false;

   @Override
   public synchronized AudioDevice createAudioDevice() throws JavaLayerException {
      if (!this.tested) {
         this.testAudioDevice();
         this.tested = true;
      }

      try {
         return this.createAudioDeviceImpl();
      } catch (Exception exception) {
         throw new JavaLayerException("unable to create JavaSound device: " + exception);
      } catch (LinkageError exception) {
         throw new JavaLayerException("unable to create JavaSound device: " + exception);
      }
   }

   public JavaSoundAudioDevice createAudioDeviceImpl() throws JavaLayerException {
      ClassLoader classLoader = this.getClass().getClassLoader();

      try {
         return (JavaSoundAudioDevice)this.instantiate(classLoader, JavaSoundAudioDevice.class.getName());
      } catch (Exception exception) {
         throw new JavaLayerException("Cannot create JavaSound device", exception);
      } catch (LinkageError exception) {
         throw new JavaLayerException("Cannot create JavaSound device", exception);
      }
   }

   public void testAudioDevice() throws JavaLayerException {
      this.createAudioDeviceImpl().test();
   }
}
