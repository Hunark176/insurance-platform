package de.hunar.insurance;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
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

    /**
     * A violated business rule or invariant is a {@code DomainException}, which the API reports as
     * 422. An IllegalArgumentException would be reported as 500 (programming error), so the code that
     * enforces the rules must not throw it. Catching one, for example around UUID.fromString, is fine.
     */
    @ArchTest
    static final ArchRule businessRulesThrowDomainExceptions = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..", "de.hunar.insurance.policy")
            .should().callConstructorWhere(target(owner(assignableTo(IllegalArgumentException.class))))
            .because("business rules and invariants signal violations with DomainException");

    @ArchTest
    static final ArchRule domainDoesNotKnowTheApiDocumentation = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAPackage("io.swagger..");
}
