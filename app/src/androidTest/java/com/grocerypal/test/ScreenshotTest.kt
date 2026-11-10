package com.grocerypal.test

/**
 * Annotation used to tag screenshot and UI capture tests that manipulate device
 * system properties (such as font scale, dark mode, or display orientation).
 *
 * Tests annotated with [@ScreenshotTest] are excluded from standard CI and developer
 * `connectedDebugAndroidTest` runs via the runner argument `notAnnotation` to ensure
 * device settings are never altered during regression test runs.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class ScreenshotTest
