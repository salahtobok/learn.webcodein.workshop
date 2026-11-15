package com.webcodein.workshop.security.passkey.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.webcodein.workshop.security.passkey",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class PasskeyArchitectureTest {

    @ArchTest
    public static final ArchRule controllersShouldResideInControllerPackage =
            classes()
                    .that().areAnnotatedWith(RestController.class)
                    .should().resideInAPackage("..controller..")
                    .andShould().haveSimpleNameEndingWith("Controller");

    @ArchTest
    public static final ArchRule servicesShouldResideInServicePackage =
            classes()
                    .that().areAnnotatedWith(Service.class)
                    .should().resideInAPackage("..service..");

    @ArchTest
    public static final ArchRule controllersShouldNotDependOnRepositories =
            noClasses()
                    .that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAnyPackage("..port..", "..adapter..");

    @ArchTest
    public static final ArchRule modelsShouldBeRecords =
            classes()
                    .that().resideInAPackage("..model..")
                    .should().beRecords();
}
