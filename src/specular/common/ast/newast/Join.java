package specular.common.ast.newast;

import specular.common.schema.AbstractTable;
import specular.common.schema.AbstractTableColumn;

public interface Join<E extends Expression, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>>
        extends Expression {

    void setOnClause(E onClause);
}
