package apap.ti._6.simbg_2106638173_be.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "id_counter")
public class IdCounter {

	@Id
	private String prefix;

	@Column(nullable = false)
	private long lastNumber;

}
