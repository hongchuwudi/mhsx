package maven_nexus;

import java.io.File;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        File indexFile = new File("D:\\02_SFdate\\nexus-maven-repository-index");

        // 1.创建线程池
        ExecutorService pool = new ThreadPoolExecutor(
                2, 4, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(10),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        // 2.提交任务
        Future<?> future = pool.submit(() -> {
            try {
                // 处理索引文件
                IndexProcessor processor = new IndexProcessor();
                processor.processToDatabase(indexFile);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        try {
            future.get();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 关闭线程池,线程池只能用finally关闭,try-with-resources默认调用的是close方法
            pool.shutdown();
        }
    }
}