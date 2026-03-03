package specular.common.gen;

import java.util.List;

import specular.common.ast.newast.Expression;
import specular.common.ast.newast.Join;
import specular.common.ast.newast.Select;
import specular.common.schema.AbstractTable;
import specular.common.schema.AbstractTableColumn;
import specular.common.schema.AbstractTables;

public interface CERTGenerator<S extends Select<J, E, T, C>, J extends Join<E, T, C>, E extends Expression, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>> {

    CERTGenerator<S, J, E, T, C> setTablesAndColumns(AbstractTables<T, C> tables);

    E generateBooleanExpression();

    S generateSelect();

    List<J> getRandomJoinClauses();

    List<E> getTableRefs();

    List<E> generateFetchColumns(boolean shouldCreateDummy);

    String generateExplainQuery(S select);

    boolean mutate(S select);
}
