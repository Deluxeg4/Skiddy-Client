package dev.skiddy.event;

import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {
   private static final Comparator<EventListener> PRIORITY_ORDER = Comparator.comparingInt(EventListener::priority);
   private static EventBus instance;
   private final Map<Class<?>, CopyOnWriteArrayList<EventListener>> handlersByEvent = new ConcurrentHashMap<>();
   private final Map<Object, List<EventListener>> handlersByListener = new ConcurrentHashMap<>();
   public static final int PRIORITY_HIGHEST = 0;
   public static final int PRIORITY_HIGH = 1;
   public static final int PRIORITY_NORMAL = 2;
   public static final int PRIORITY_LOW = 3;
   public static final int PRIORITY_LOWEST = 4;

   public static void setInstance(EventBus eventBus) {
      instance = eventBus;
   }

   public static void post(Event event) {
      EventBus bus = instance;
      if (bus != null) {
         bus.dispatch(event);
      }
   }

   public void register(Object listener) {
      for (EventListener handler : this.handlersByListener.computeIfAbsent(listener, this::findHandlers)) {
         CopyOnWriteArrayList<EventListener> sameEvent = this.handlersByEvent.computeIfAbsent(handler.eventType(), EventBus::newHandlerList);
         if (sameEvent.addIfAbsent(handler)) {
            sameEvent.sort(PRIORITY_ORDER);
         }
      }
   }

   private List<EventListener> findHandlers(Object listener) {
      ArrayList<EventListener> handlers = new ArrayList<>();
      Method[] methods = listener.getClass().getDeclaredMethods();

      for (Method method : methods) {
         if (method.isAnnotationPresent(Subscribe.class) && method.getParameterCount() == 1) {
            Class<?> parameterType = method.getParameterTypes()[0];
            if (Event.class.isAssignableFrom(parameterType)) {
               handlers.add(this.createHandler(listener, method, method.getAnnotation(Subscribe.class)));
            }
         }
      }

      return handlers;
   }

   private EventListener createHandler(Object listener, Method method, Subscribe annotation) {
      Class<?> eventType = method.getParameterTypes()[0];

      try {
         Class<?> owner = method.getDeclaringClass();
         Lookup lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup());
         MethodHandle target = lookup.unreflect(method);
         CallSite callSite = LambdaMetafactory.metafactory(
            lookup,
            "accept",
            MethodType.methodType(Consumer.class, owner),
            MethodType.methodType(void.class, Object.class),
            target,
            MethodType.methodType(void.class, eventType)
         );
         MethodHandle factory = callSite.getTarget();
         Consumer<Event> consumer = (Consumer)factory.invoke((Object)listener);
         return new EventListener(listener, eventType, consumer, annotation.priority());
      } catch (Throwable exception) {
         throw new RuntimeException("Failed to create event dispatcher for " + method, exception);
      }
   }

   public void unregister(Object listener) {
      for (List<EventListener> handlers : this.handlersByEvent.values()) {
         handlers.removeIf(handler -> isOwnedBy(listener, handler));
      }
   }

   public void clear() {
      this.handlersByEvent.clear();
      this.handlersByListener.clear();
   }

   public void dispatch(Event event) {
      List<EventListener> handlers = this.handlersByEvent.get(event.getClass());
      if (handlers != null) {
         for (EventListener handler : handlers) {
            try {
               handler.invoke(event);
            } catch (Throwable exception) {
               System.err.println("Error dispatching event " + event.getClass().getSimpleName() + " to " + handler.listener().getClass().getSimpleName());
               exception.printStackTrace();
            }
         }
      }
   }

   private static boolean isOwnedBy(Object listener, EventListener handler) {
      return handler.listener() == listener;
   }

   private static CopyOnWriteArrayList<EventListener> newHandlerList(Class<?> eventClass) {
      return new CopyOnWriteArrayList<>();
   }
}
