package pokebase.dao;

import java.sql.SQLException;
import java.util.List;

import pokebase.model.Collector;

/**
 * The agreed contract between the GUI and the data layer for collectors.
 * The GUI codes against this interface; the data-layer lead writes JdbcCollectorDao to implement it.
 * Use the same pattern for every other entity.
 */
public interface CollectorDao {

    /** Collectors whose username or email contains the text (case-insensitive). Empty text returns everyone. */
    List<Collector> search(String text) throws SQLException;

    /** Inserts the collector and returns it with its new id. */
    Collector insert(Collector collector) throws SQLException;

    void update(Collector collector) throws SQLException;

    void delete(int collectorId) throws SQLException;
}
