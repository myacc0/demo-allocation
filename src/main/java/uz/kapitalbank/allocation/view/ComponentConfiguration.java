package uz.kapitalbank.allocation.view;

import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.sys.registration.ComponentRegistration;
import io.jmix.flowui.sys.registration.ComponentRegistrationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ComponentConfiguration {

    @Bean
    public ComponentRegistration actionButton() {
        return ComponentRegistrationBuilder.create(ActionButton.class)
                .replaceComponent(JmixButton.class)
                .build();
    }
}
