package app.moments.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class SlugGeneratorTest {

    @Test
    void generaCodigosLegiblesYDistintos() {
        var gen = new SlugGenerator();
        var seen = new HashSet<String>();
        for (int i = 0; i < 1000; i++) {
            var slug = gen.next();
            assertThat(slug).matches("[a-hjkmnp-z2-9]{8}");
            seen.add(slug);
        }
        assertThat(seen).hasSize(1000);
    }
}
