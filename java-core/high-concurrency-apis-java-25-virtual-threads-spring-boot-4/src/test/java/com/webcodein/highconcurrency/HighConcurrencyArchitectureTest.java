package com.webcodein.highconcurrency;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.Executors;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.webcodein.highconcurrency", importOptions = ImportOption.DoNotIncludeTests.class)
public class HighConcurrencyArchitectureTest {

    @ArchTest
    static final ArchRule controllersResideInApiPackage =
            classes().that().areAnnotatedWith(RestController.class)
                    .should().resideInAPackage("..api..")
                    .as("Controllers must reside in ..api..");

    @ArchTest
    static final ArchRule servicesResideInServicePackage =
            classes().that().areAnnotatedWith(Service.class)
                    .should().resideInAPackage("..service..")
                    .as("Services must reside in ..service..");

    @ArchTest
    static final ArchRule servicesMustNotDependOnApi =
            noClasses().that().resideInAPackage("..service..")
                    .should().dependOnClassesThat().resideInAPackage("..api..")
                    .as("Service layer must not depend on controllers or advice");

    @ArchTest
    static final ArchRule noThreadLocalAllowedPreferScopedValue =
            noClasses().should().dependOnClassesThat()
                    .haveFullyQualifiedName(ThreadLocal.class.getName())
                    .as("Use Java 25 ScopedValue instead of ThreadLocal to prevent virtual-thread memory leaks");

    @ArchTest
    static final ArchRule noUnboundedOrPlatformThreadPools =
            noClasses().should().callMethod(Executors.class, "newCachedThreadPool")
                    .orShould().callMethod(Executors.class, "newFixedThreadPool", int.class)
                    .as("Use Executors.newVirtualThreadPerTaskExecutor() bounded by Semaphore bulkheads");

    @ArchTest
    static final ArchRule noFieldInjection =
            GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
}
