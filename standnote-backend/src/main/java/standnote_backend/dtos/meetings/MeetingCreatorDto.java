package standnote_backend.dtos.meetings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeetingCreatorDto {
    private UUID id;
    private String fullName;
    private String email;
}

