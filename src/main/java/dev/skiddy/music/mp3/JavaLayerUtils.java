package dev.skiddy.music.mp3;

import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Array;

public class JavaLayerUtils {
   private static JavaLayerHook javaLayerHook = null;

   public static Object deserialize(InputStream inputStream, Class<?> clazz) throws IOException {
      if (clazz == null) {
         throw new NullPointerException("cls");
      } else {
         Object obj = deserialize(inputStream, clazz);
         if (!clazz.isInstance(obj)) {
            throw new InvalidObjectException("type of deserialized instance not of required class.");
         } else {
            return obj;
         }
      }
   }

   public static Object deserialize(InputStream inputStream) throws IOException {
      if (inputStream == null) {
         throw new NullPointerException("in");
      }

      ObjectInputStream objectInputStream = new ObjectInputStream(inputStream);

      try {
         return objectInputStream.readObject();
      } catch (ClassNotFoundException exception) {
         throw new InvalidClassException(exception.toString());
      }
   }

   public static Object deserializeArray(InputStream inputStream, Class<?> clazz) throws IOException {
      int length = 512;
      if (clazz == null) {
         throw new NullPointerException("elemType");
      } else {
         Object obj = deserialize(inputStream);
         Class<?> clazz2 = obj.getClass();
         if (!clazz2.isArray()) {
            throw new InvalidObjectException("object is not an array");
         } else if (clazz2.getComponentType() != clazz) {
            throw new InvalidObjectException("unexpected array component type");
         } else {
            int arrayLength = Array.getLength(obj);
            if (arrayLength != length) {
               throw new InvalidObjectException("array length mismatch");
            } else {
               return obj;
            }
         }
      }
   }

   public static Object deserializeArrayResource(String name, Class<?> clazz) throws IOException {
      InputStream inputStream = getResourceAsStream(name);
      if (inputStream == null) {
         throw new IOException("unable to load resource '" + name + "'");
      } else {
         return deserializeArray(inputStream, clazz);
      }
   }

   public static void serialize(OutputStream outputStream, Object obj) throws IOException {
      if (outputStream == null) {
         throw new NullPointerException("out");
      }

      if (obj == null) {
         throw new NullPointerException("obj");
      }

      new ObjectOutputStream(outputStream).writeObject(obj);
   }

   public static synchronized void setJavaLayerHook(JavaLayerHook javaLayerHook) {
      JavaLayerUtils.javaLayerHook = javaLayerHook;
   }

   public static synchronized JavaLayerHook getJavaLayerHook() {
      return javaLayerHook;
   }

   public static synchronized InputStream getResourceAsStream(String name) {
      return JavaLayerUtils.class.getResourceAsStream(name);
   }
}
