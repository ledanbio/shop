package org.ledanbio.shop.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;

import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Modular monolith boundaries (plan step 1: "Forbid cross-domain repository injection").
 *
 * <p>Each bounded context (user, catalog, cart, order, review, media) owns its JPA
 * repositories. Cross-domain data access is allowed only through the owning domain's
 * service layer, never through another domain's repository.</p>
 *
 * <p>As of plan step 8 the user, catalog, cart, order and review domains have been
 * extracted into dedicated services, so the monolith only guards the domains it
 * still owns (media).</p>
 */
@AnalyzeClasses(packages = "org.ledanbio.shop", importOptions = ImportOption.DoNotIncludeTests.class)
public class DomainBoundaryTest {

    private static final List<String> DOMAINS =
            List.of("media");

    @ArchTest
    static void crossDomainRepositoryDependenciesAreForbidden(JavaClasses classes) {
        for (String from : DOMAINS) {
            for (String to : DOMAINS) {
                if (from.equals(to)) {
                    continue;
                }
                noClasses()
                        .that().resideInAPackage(".." + from + "..")
                        .should().dependOnClassesThat()
                        .resideInAPackage(".." + to + ".repository..")
                        .as("domain [" + from + "] must not depend on [" + to +
                                "] repositories; use the owning domain's service instead")
                        .check(classes);
            }
        }
    }

    @ArchTest
    static void repositoriesAreOnlyAccessedFromTheirOwningDomain(JavaClasses classes) {
        for (String domain : DOMAINS) {
            noClasses()
                    .that()
                    .resideInAnyPackage("..media..")
                    .and().resideOutsideOfPackage(".." + domain + "..")
                    .should().dependOnClassesThat()
                    .resideInAPackage(".." + domain + ".repository..")
                    .as("repositories of [" + domain + "] domain must be accessed only from [" +
                            domain + "]")
                    // The media domain owns no JPA repository (uploaded files live on disk),
                    // so this rule intentionally matches zero classes and must not fail.
                    .allowEmptyShould(true)
                    .check(classes);
        }
    }
}
