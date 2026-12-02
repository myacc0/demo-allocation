package uz.kapitalbank.allocation.service;

import io.jmix.core.event.EntitySavingEvent;
import io.jmix.data.Sequence;
import io.jmix.data.Sequences;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.HasSysCode;

@Component
public class SysCodeAssigner {

    private final Sequences sequences;

    public SysCodeAssigner(Sequences sequences) {
        this.sequences = sequences;
    }

    @EventListener
    public void onSaving(EntitySavingEvent<?> event) {
        if (event.getEntity() instanceof HasSysCode entity && entity.getSysCode() == null) {
            String prefix = entity.sysCodePrefix();
            long next = sequences.createNextValue(Sequence.withName("alloc_sys_code_" + prefix.toLowerCase()));
            entity.setSysCode("%s-%06d".formatted(prefix, next));
        }
    }
}
