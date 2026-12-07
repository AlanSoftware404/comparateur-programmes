package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RobotsTxtTest {

    private static final String ROBOTS = """
            # Robots génériques
            User-agent: *
            Disallow: /admin/
            Disallow: /*.pdf$
            Allow: /documents/

            User-agent: AutreRobot
            Disallow: /
            """;

    @Test
    void laRegleLaPlusLongueGagne() {
        RobotsTxt robots = RobotsTxt.lire(ROBOTS, "ComparateurProgrammes");

        assertThat(robots.autorise("/admin/page")).isFalse();
        assertThat(robots.autorise("/rapport.pdf")).isFalse();          // joker * et fin $
        assertThat(robots.autorise("/documents/programme.pdf")).isTrue(); // Allow plus long que /*.pdf$
        assertThat(robots.autorise("/rapport.pdf?v=2")).isTrue();       // $ : le chemin ne finit pas par .pdf
        assertThat(robots.autorise("/")).isTrue();
    }

    @Test
    void leGroupeQuiNommeLeRobotRemplaceLeGroupeGenerique() {
        RobotsTxt robots = RobotsTxt.lire(ROBOTS + """

                User-agent: ComparateurProgrammes
                Disallow: /prive/
                """, "ComparateurProgrammes");

        assertThat(robots.autorise("/prive/x")).isFalse();
        assertThat(robots.autorise("/admin/page")).isTrue(); // les règles de « * » ne s'appliquent plus
    }

    @Test
    void sansRegleToutEstAutorise() {
        assertThat(RobotsTxt.lire("User-agent: *\nDisallow:\n", "ComparateurProgrammes").autorise("/tout")).isTrue();
        assertThat(RobotsTxt.toutAutorise().autorise("/tout")).isTrue();
    }
}
