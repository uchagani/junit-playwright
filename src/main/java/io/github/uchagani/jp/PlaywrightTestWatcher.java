package io.github.uchagani.jp;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Tracing;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import static io.github.uchagani.jp.APIRequestContextParameterResolver.closeAPIRequestContext;
import static io.github.uchagani.jp.ExtensionUtils.getBrowserConfig;
import static io.github.uchagani.jp.PlaywrightParameterResolver.closePlaywright;

public class PlaywrightTestWatcher implements TestWatcher {
    @Override
    public void testSuccessful(ExtensionContext extensionContext) {
        BrowserConfig browserConfig = getBrowserConfig(extensionContext);
        if (browserConfig.getEnableTracing()) {
            if (!browserConfig.getSaveTraceOnlyOnFailure()) {
                stopTrace(extensionContext);
            }
        }
        cleanup(extensionContext);
    }

    @Override
    public void testAborted(ExtensionContext extensionContext, Throwable cause) {
        BrowserConfig browserConfig = getBrowserConfig(extensionContext);
        if (browserConfig.getEnableTracing()) {
            if (!browserConfig.getSaveTraceOnlyOnFailure()) {
                stopTrace(extensionContext);
            }
        }
        cleanup(extensionContext);
    }

    @Override
    public void testFailed(ExtensionContext extensionContext, Throwable cause) {
        BrowserConfig browserConfig = getBrowserConfig(extensionContext);
        if (browserConfig.getEnableTracing()) {
            stopTrace(extensionContext);
        }
        cleanup(extensionContext);
    }

    private void stopTrace(ExtensionContext extensionContext) {
        BrowserConfig config = getBrowserConfig(extensionContext);
        BrowserContext browserContext = BrowserContextParameterResolver.getBrowserContext(extensionContext);
        Path tracePath = Paths.get(String.valueOf(config.getOutputDirectory()), getSafeTestName(extensionContext));
        Tracing.StopOptions stopOptions = new Tracing.StopOptions().setPath(tracePath);
        browserContext.tracing().stop(stopOptions);
    }

    private String getSafeTestName(ExtensionContext extensionContext) {
        String testName = extensionContext.getRequiredTestClass() + "." + extensionContext.getDisplayName();
        String safeName = testName.replaceAll("[^A-Za-z0-9._() $-]", "_");
        // Keep the filename short enough to leave room for the output directory on Windows.
        String prefix = safeName.substring(0, Math.min(safeName.length(), 120));
        UUID testId = UUID.nameUUIDFromBytes(extensionContext.getUniqueId().getBytes(StandardCharsets.UTF_8));
        return prefix + "-" + testId + ".zip";
    }

    private void cleanup(ExtensionContext extensionContext) {
        closeAPIRequestContext(extensionContext);
        closePlaywright(extensionContext);
    }
}
