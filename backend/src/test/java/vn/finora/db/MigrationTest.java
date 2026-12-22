package vn.finora.db;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import vn.finora.support.IntegrationTest;

@IntegrationTest
class MigrationTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private FindByIndexNameSessionRepository<? extends Session> sessions;

    @Test
    void allMigrationsAreApplied() {
        assertThat(flyway.info().applied()).isNotEmpty();
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    @Test
    void sessionTablesWorkWithSpringSession() {
        saveFindAndDelete(sessions);
    }

    private static <S extends Session> void saveFindAndDelete(FindByIndexNameSessionRepository<S> repository) {
        S session = repository.createSession();
        session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, "migration-test");
        session.setAttribute("note", "Xin chào");
        repository.save(session);

        assertThat(repository.findByPrincipalName("migration-test")).containsOnlyKeys(session.getId());
        S loaded = repository.findById(session.getId());
        assertThat(loaded.<String>getAttribute("note")).isEqualTo("Xin chào");
        assertThat(loaded.getMaxInactiveInterval()).hasDays(7);

        repository.deleteById(session.getId());
        assertThat(repository.findByPrincipalName("migration-test")).isEmpty();
    }
}
