package pro.bakoai.apipvittransaction.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;
import pro.bakoai.apipvittransaction.entities.dtos.PsigMismatchCsv;

import java.util.List;

@Getter
public class PsigMismatchEvent extends ApplicationEvent {
    private final List<PsigMismatchCsv> mismatches;
    private boolean isPsig;

    public PsigMismatchEvent(Object source, List<PsigMismatchCsv> mismatches, boolean isPsig) {
        super(source);
        this.mismatches = mismatches;
        this.isPsig = isPsig;
    }

}
