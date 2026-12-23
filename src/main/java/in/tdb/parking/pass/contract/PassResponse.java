package in.tdb.parking.pass.contract;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PassResponse {

    private String passNumber;
    private String vehicle;
    private String qrText;
    private String qrImageUrl;
}
