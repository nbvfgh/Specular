package specular.common.ast.newast;

import java.util.List;

import specular.common.schema.AbstractTable;
import specular.common.schema.AbstractTableColumn;

public interface Select<J extends Join<E, T, C>, E extends Expression, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>>
        extends Expression {

    List<E> getFromList();

    void setFromList(List<E> fromList);

    Expression getWhereClause();

    void setWhereClause(E whereClause);

    void setGroupByClause(List<E> groupByClause);

    List<E> getGroupByClause();

    void setLimitClause(E limitClause);

    Expression getLimitClause();

    List<E> getOrderByClauses();

    void setOrderByClauses(List<E> orderBy);

    void setOffsetClause(E offsetClause);

    Expression getOffsetClause();

    void setFetchColumns(List<E> fetchColumns);

    List<E> getFetchColumns();

    void setJoinClauses(List<J> joinStatements);

    List<J> getJoinClauses();

    void setHavingClause(E havingClause);

    Expression getHavingClause();

    String asString();
}
