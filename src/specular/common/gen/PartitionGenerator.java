package specular.common.gen;

import specular.common.ast.newast.Expression;
import specular.common.schema.AbstractTableColumn;

public interface PartitionGenerator<E extends Expression, C extends AbstractTableColumn<?, ?>> {

    /**
     * Negates a predicate (i.e., uses a NOT operator).
     *
     * @param predicate
     *            the boolean predicate.
     *
     * @return the negated predicate.
     */
    E negatePredicate(E predicate);

    /**
     * Checks if an expression evaluates to NULL (i.e., implements the IS NULL operator).
     *
     * @param expr
     *            the expression
     *
     * @return an expression that checks whether the expression evaluates to NULL.
     */
    E isNull(E expr);
}
