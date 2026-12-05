package de.hunar.insurance;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Layer rules inside the modules (ADR 0007). {@link ModularityTest} checks the boundaries
 * between modules; this test checks the direction of dependencies within them.
 */
@AnalyzeClasses(packages = "de.hunar.insurance", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainDoesNotDependOnOuterLayers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..application..", "..controller..", "..dto..", "..mapper..");

    @ArchTest
    static final ArchRule applicationDoesNotKnowTheWebLayer = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..controller..", "..dto..", "..mapper..", "org.springframework.web..");

    @ArchTest
    static final ArchRule applicationDoesNotBuildHttpPageResponses = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat()
            .haveFullyQualifiedName("de.hunar.insurance.shared.web.PageResponse");

    @ArchTest
    static final ArchRule domainDoesNotKnowTheApiDocumentation = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAPackage("io.swagger..");
}
