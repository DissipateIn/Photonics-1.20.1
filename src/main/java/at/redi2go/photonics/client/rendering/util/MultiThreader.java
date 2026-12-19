package at.redi2go.photonics.client.rendering.util;

import at.redi2go.photonics.client.config.PhotonicsConfig;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class MultiThreader {
   public static final int DEFAULT_THREAD_COUNT = Math.max(Runtime.getRuntime().availableProcessors() / 2, 1);
   private static final ExecutorService MULTI_THREAD_SERVICE = Executors.newFixedThreadPool(DEFAULT_THREAD_COUNT, MultiThreader.CallAwareThread::new);
   private static final ExecutorService SINGLE_THREAD_SERVICE = Executors.newSingleThreadExecutor(MultiThreader.CallAwareThread::new);
   private static volatile ExecutorService EXECUTOR_SERVICE = SINGLE_THREAD_SERVICE;
   private static final PhotonicsConfig.Observer<Boolean> CONFIG_OBSERVER = PhotonicsConfig.observe(c -> c.multiThreadingEnabled, MultiThreader::setMultiThreading);

   private MultiThreader() {
   }

   public static void runAndWait(int dispatchCount, Consumer<Integer> consumer) {
      try {
         run(dispatchCount, consumer).get();
      } catch (InterruptedException exception) {
         Thread.currentThread().interrupt();
         throw new IllegalStateException("Interrupted while waiting for parallel work", exception);
      } catch (ExecutionException exception) {
         Throwable cause = exception.getCause();
         if (cause instanceof RuntimeException runtimeException) {
            throw runtimeException;
         }
         if (cause instanceof Error error) {
            throw error;
         }
         throw new IllegalStateException("Parallel work failed", cause);
      }
   }

   public static CompletableFuture<Void> run(int dispatchCount, Consumer<Integer> consumer) {
      if (dispatchCount <= 0) {
         return CompletableFuture.completedFuture(null);
      }

      // A worker that waits for work submitted to the same bounded pool can
      // deadlock when every worker does so. Execute nested batches inline.
      if (Thread.currentThread() instanceof MultiThreader.CallAwareThread) {
         try {
            for (int i = 0; i < dispatchCount; i++) {
               consumer.accept(i);
            }
            return CompletableFuture.completedFuture(null);
         } catch (Throwable throwable) {
            return CompletableFuture.failedFuture(throwable);
         }
      }

      // Keep one executor for the whole batch even if the user toggles the
      // setting while tasks are being submitted.
      ExecutorService executor = EXECUTOR_SERVICE;
      CompletableFuture<?>[] futures = new CompletableFuture<?>[dispatchCount];
      for (int i = 0; i < dispatchCount; i++) {
         int taskIndex = i;
         futures[i] = CompletableFuture.runAsync(() -> consumer.accept(taskIndex), executor);
      }
      return CompletableFuture.allOf(futures);
   }

   public static boolean getMultiThreading() {
      return EXECUTOR_SERVICE == MULTI_THREAD_SERVICE;
   }

   public static int getThreadCount() {
      return getMultiThreading() ? DEFAULT_THREAD_COUNT : 1;
   }

   public static void setMultiThreading(boolean multiThreading) {
      EXECUTOR_SERVICE = multiThreading ? MULTI_THREAD_SERVICE : SINGLE_THREAD_SERVICE;
   }

   static {
      setMultiThreading(PhotonicsConfig.isMultiThreadingEnabled());
   }

   private static class CallAwareThread extends Thread {
      public CallAwareThread(Runnable target) {
         super(target, "WorldCompileWorker " + UUID.randomUUID());
         setDaemon(true);
      }
   }
}
