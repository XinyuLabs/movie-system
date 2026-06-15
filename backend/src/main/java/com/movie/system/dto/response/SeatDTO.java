package com.movie.system.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SeatDTO {

    private Long showSeatId;
    private Long seatId;
    private String rowLabel;
    private String colLabel;
    private String type;
    private String status;
}
