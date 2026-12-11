package com.lighthouse.compliance.ifcam.domain;

import com.lighthouse.compliance.calculation.domain.EmailAddress;
import com.lighthouse.compliance.calculation.domain.HrColumns;
import com.lighthouse.compliance.calculation.domain.IsoDate;
import com.lighthouse.compliance.calculation.domain.MovementInput;
import com.lighthouse.compliance.calculation.domain.PersonProfile;
import com.lighthouse.compliance.calculation.domain.Population;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.json.JsonParserFactory;

final class MovementCauses {

    private MovementCauses() {
    }

    static Map<String, String> byPersonKey(List<MovementInput> movements, Population population, LocalDate referenceDate) {
        Set<String> seen = new HashSet<>();
        Map<String, String> causes = new HashMap<>();
        movements.stream()
                .filter(movement -> IsoDate.parse(movement.effectiveDate()).map(date -> !date.isAfter(referenceDate)).orElse(false))
                .sorted(Comparator.comparing((MovementInput movement) -> IsoDate.parse(movement.effectiveDate()).orElseThrow())
                        .thenComparing(MovementInput::id))
                .filter(movement -> seen.add(movement.id()))
                .forEach(movement -> person(movement, population).ifPresent(person -> causes.put(person.key(), movement.id())));
        return causes;
    }

    private static Optional<PersonProfile> person(MovementInput movement, Population population) {
        String before = EmailAddress.normalize(movement.emailBefore());
        if (!before.isEmpty()) {
            return population.findIncludingAliases(before);
        }
        Object email = JsonParserFactory.getJsonParser().parseMap(movement.afterJson()).get(HrColumns.EMAIL_KLX);
        return population.find(EmailAddress.normalize(email == null ? "" : String.valueOf(email)));
    }
}
