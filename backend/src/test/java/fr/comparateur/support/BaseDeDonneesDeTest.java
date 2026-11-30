package fr.comparateur.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base PostgreSQL + pgvector pour les tests.
 * - Docker disponible : Testcontainers démarre un conteneur jetable, branché automatiquement (@ServiceConnection).
 * - Sinon : les tests utilisent la base de application.yml (docker compose up -d, ou un PostgreSQL local).
 */
@TestConfiguration(proxyBeanMethods = false)
public class BaseDeDonneesDeTest {

    @Bean
    @ServiceConnection
    @Conditional(DockerDisponible.class)
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres"));
    }

    static class DockerDisponible implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            try {
                return DockerClientFactory.instance().isDockerAvailable();
            } catch (RuntimeException e) {
                return false;
            }
        }
    }
}
