package io.github.uchagani.jp;

import io.github.uchagani.jp.configs.TraceBrowserConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Execution(ExecutionMode.SAME_THREAD)
public class TraceTests {
    @Test
    void verifyTraceTestStats() throws IOException {
        EngineTestKit
                .engine("junit-jupiter")
                .selectors(selectClass(TraceTestCase.class))
                .execute();

        List<Method> testMethods = Arrays.stream(TraceTestCase.class.getMethods())
                .filter(m -> m.isAnnotationPresent(Test.class)).collect(Collectors.toList());

        for (Method test : testMethods) {
            BrowserConfig config = getBrowserConfig(test.getAnnotation(UseBrowserConfig.class).value());
            Path outputDir = config.getOutputDirectory();
            String tracePattern = "glob:**" + getTraceFilePattern(test.getName() + "(Page)");

            if (test.getName().endsWith("isCreated")) {
                assertThat(outputDir).isDirectoryContaining(tracePattern);
            } else if (test.getName().endsWith("isNotCreated")) {
                assertThat(outputDir).isDirectoryNotContaining(tracePattern);
            }
        }

        Path outputDir = new TraceBrowserConfig().getBrowserConfig().getOutputDirectory();
        try (DirectoryStream<Path> traces = Files.newDirectoryStream(outputDir, getTraceFilePattern("TestName - value_1"))) {
            assertThat(traces).hasSize(2);
        }
    }

    private String getTraceFilePattern(String displayName) {
        return TraceTestCase.class + "." + displayName + "-*.zip";
    }

    private BrowserConfig getBrowserConfig(Class<? extends PlaywrightBrowserConfig> clazz) {
        try {
            return clazz.getConstructor().newInstance().getBrowserConfig();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
