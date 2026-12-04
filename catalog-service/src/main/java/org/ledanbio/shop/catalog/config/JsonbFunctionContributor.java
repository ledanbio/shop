package org.ledanbio.shop.catalog.config;
 
import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.FunctionContributor;
import org.hibernate.type.StandardBasicTypes;
 
public class JsonbFunctionContributor implements FunctionContributor {
 
    @Override
    public void contributeFunctions(FunctionContributions functionContributions) {
        // Renders as: (?1 @> CAST(?2 AS jsonb))
        // This is a SQL text template, NOT a stored function — the @>
        // operator appears literally in the generated query, so it is
        // indistinguishable from hand-written SQL to the planner and to
        // the GIN index on `attributes`.
        functionContributions.getFunctionRegistry().registerPattern(
                "jsonb_contains",
                "(?1 @> CAST(?2 AS jsonb))",
                functionContributions.getTypeConfiguration()
                        .getBasicTypeRegistry()
                        .resolve(StandardBasicTypes.BOOLEAN)
        );
    }
}
