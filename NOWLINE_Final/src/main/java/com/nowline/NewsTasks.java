package com.nowline;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;

// The main thread produces category jobs; worker threads consume them.
final class NewsTasks {
    private static class CategoryQueue {
        private final Queue<String> pending=new LinkedList<>();
        private boolean closed;
        synchronized void add(String category) { pending.add(category); notifyAll(); }
        synchronized String take() throws InterruptedException {
            while(pending.isEmpty() && !closed) wait();
            return pending.poll(); // null means all jobs have been produced and consumed
        }
        synchronized void close() { closed=true; notifyAll(); }
    }
    static List<Article> collect(List<String> categories, Function<String,List<Article>> fetch) {
        List<Article> result=new ArrayList<>();
        if(categories.isEmpty()) return result;
        CategoryQueue queue=new CategoryQueue();
        int workers=Math.min(3,categories.size());
        ExecutorService pool=Executors.newFixedThreadPool(workers);
        try {
            List<Future<List<Article>>> futures=new ArrayList<>();
            for(int i=0;i<workers;i++) futures.add(pool.submit(() -> {
                List<Article> batch=new ArrayList<>();
                String category;
                while((category=queue.take())!=null) {
                    try { batch.addAll(fetch.apply(category)); }
                    catch(RuntimeException e) { System.out.println("Category failed: " + category); }
                }
                return batch;
            }));
            for(String category:new LinkedHashSet<>(categories)) queue.add(category);
            queue.close();
            for(Future<List<Article>> future:futures) {
                try { result.addAll(future.get()); }
                catch(ExecutionException e) { System.out.println("News worker failed."); }
            }
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
        finally { queue.close(); pool.shutdownNow(); }
        return result;
    }
}
