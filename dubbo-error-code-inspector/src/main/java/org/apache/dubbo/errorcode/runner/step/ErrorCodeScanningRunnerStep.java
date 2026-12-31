package org.apache.dubbo.errorcode.runner.step;

import org.apache.dubbo.errorcode.config.ErrorCodeInspectorConfig;
import org.apache.dubbo.errorcode.extractor.ErrorCodeExtractor;
import org.apache.dubbo.errorcode.extractor.JavassistConstantPoolErrorCodeExtractor;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.runner.RunnerStep;
import org.apache.dubbo.errorcode.runner.RunnerStepChain;
import org.apache.dubbo.errorcode.util.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Info here.
 */
public class ErrorCodeScanningRunnerStep implements RunnerStep {
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(16, 32, 2, TimeUnit.MINUTES, new LinkedBlockingQueue<>());

    private final ErrorCodeExtractor errorCodeExtractor = new JavassistConstantPoolErrorCodeExtractor();

    @Override
    public void run(Map<String, Object> data, RunnerStepChain chain) {
        System.out.println("Scanning error codes and detecting invalid logger invocation...");

        long millis1 = System.currentTimeMillis();

        List<Path> targetFolders = FileUtils.getAllClassFilePaths((String) data.get("directoryToInspect"));
        Map<Path, List<String>> fileBasedCodes = new HashMap<>(1024);
        List<String> codes = Collections.synchronizedList(new ArrayList<>(30));
        Map<String, List<MethodDefinition>> illegalLoggerMethodInvocations = new ConcurrentHashMap<>(256);

        CountDownLatch countDownLatch = new CountDownLatch(targetFolders.size());

        for (Path folder : targetFolders) {
            executor.submit(() -> handleSinglePackageFolder(
                    fileBasedCodes,
                    codes,
                    illegalLoggerMethodInvocations,
                    countDownLatch,
                    folder, (String) data.get("directoryToInspect")));
        }

        try {
            countDownLatch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        data.put("fileBasedCodes", fileBasedCodes);
        data.put("codes", codes);
        data.put("illegalLoggerMethodInvocations", illegalLoggerMethodInvocations);

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));

        executor.shutdown();

        chain.run(data);
    }

    private void handleSinglePackageFolder(Map<Path, List<String>> fileBasedCodes,
                                                  List<String> codes,
                                                  Map<String, List<MethodDefinition>> illegalLoggerMethodInvocation,
                                                  CountDownLatch countDownLatch,
                                                  Path folder, String directoryToInspect) {

        try (Stream<Path> classFilesStream = Files.walk(folder)) {

            List<Path> classFiles = classFilesStream
                    .filter(x -> x.toFile().isFile())
                    .filter(x -> !ErrorCodeInspectorConfig.EXCLUSIONS.contains(Paths.get(directoryToInspect).relativize(x).toString()))
                    .collect(Collectors.toList());

            classFiles.forEach(x -> {

                List<String> fileBasedCodesErrorCodeList = new ArrayList<>(4);
                List<String> extractedCodeList = errorCodeExtractor.getErrorCodes(x.toString());
                illegalLoggerMethodInvocation.put(x.toString(), errorCodeExtractor.getIllegalLoggerMethodInvocations(x.toString()));

                if (!extractedCodeList.isEmpty()) {
                    fileBasedCodesErrorCodeList.addAll(extractedCodeList.stream().distinct().collect(Collectors.toList()));
                    fileBasedCodes.put(x, fileBasedCodesErrorCodeList);

                    codes.addAll(extractedCodeList);
                }
            });

        } catch (IOException ignored) {
            // ignored.
        } finally {
            countDownLatch.countDown();
        }
    }
}
