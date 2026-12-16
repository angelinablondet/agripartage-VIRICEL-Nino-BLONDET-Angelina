package fr.lns.agripartage.commun;

import java.util.Locale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

/**
 * Messages de validation toujours en français.
 * <p>
 * Sans cela, la langue dépend du client ou, à défaut, du serveur : l'image Docker est en anglais.
 */
@Configuration
public class LangueConfig {

    /** Le nom « localeResolver » est imposé par Spring MVC. */
    @Bean
    public LocaleResolver localeResolver() {
        return new FixedLocaleResolver(Locale.FRENCH);
    }
}
