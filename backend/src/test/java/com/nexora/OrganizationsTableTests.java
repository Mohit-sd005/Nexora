package com.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

@DatabaseIntegrationTest
class OrganizationsTableTests {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private EmbeddedPostgres embeddedPostgres;

    @Test
    void usesTheTemporaryDatabase() {
        int port = jdbcClient.sql("select inet_server_port()").query(Integer.class).single();

        assertThat(port).isEqualTo(embeddedPostgres.getPort());
    }

    // The next two tests insert the same row. Both pass only if each one starts clean.

    @Test
    void savesAnOrganization() {
        assertThat(countOrganizations()).isZero();
        insertOrganization("Acme", "acme");
        assertThat(countOrganizations()).isOne();
    }

    @Test
    void startsCleanForEveryTest() {
        assertThat(countOrganizations()).isZero();
        insertOrganization("Acme", "acme");
        assertThat(countOrganizations()).isOne();
    }

    @Test
    void rejectsADuplicateSlug() {
        insertOrganization("Acme", "acme");

        assertThatThrownBy(() -> insertOrganization("Another Acme", "acme"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private int countOrganizations() {
        return jdbcClient.sql("select count(*) from nexora.organizations")
                .query(Integer.class)
                .single();
    }

    private void insertOrganization(String name, String slug) {
        jdbcClient.sql("insert into nexora.organizations (name, slug) values (:name, :slug)")
                .param("name", name)
                .param("slug", slug)
                .update();
    }
}
