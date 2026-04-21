package softuni.exam.service.impl;

import com.google.gson.Gson;
import org.springframework.stereotype.Service;
import softuni.exam.models.dto.ImportConstellationDTO;
import softuni.exam.models.entity.Constellation;
import softuni.exam.repository.ConstellationRepository;
import softuni.exam.service.ConstellationService;
import softuni.exam.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ConstellationServiceImpl implements ConstellationService {

    private static final String CONSTELLATIONS_FILE_PATH = "src/main/resources/files/json/constellations.json";

    private final ConstellationRepository constellationRepository;
    private final Gson gson;
    private final ValidationUtil validationUtil;

    public ConstellationServiceImpl(ConstellationRepository constellationRepository, Gson gson, ValidationUtil validationUtil) {
        this.constellationRepository = constellationRepository;
        this.gson = gson;
        this.validationUtil = validationUtil;
    }

    @Override
    public boolean areImported() {
        return this.constellationRepository.count() > 0;
    }

    @Override
    public String readConstellationsFromFile() throws IOException {
        return Files.readString(Path.of(CONSTELLATIONS_FILE_PATH));
    }

    @Override
    public String importConstellations() throws IOException {
        StringBuilder sb = new StringBuilder();

        ImportConstellationDTO[] constellationImportDTOs =
                this.gson.fromJson(readConstellationsFromFile(), ImportConstellationDTO[].class);

        for (ImportConstellationDTO constellationImportDTO : constellationImportDTOs) {
            boolean isValid = this.validationUtil.isValid(constellationImportDTO)
                    && this.constellationRepository.findByName(constellationImportDTO.getName()).isEmpty();

            if (!isValid) {
                sb.append("Invalid constellation").append(System.lineSeparator());
                continue;
            }

            Constellation constellation = new Constellation();
            constellation.setName(constellationImportDTO.getName());
            constellation.setDescription(constellationImportDTO.getDescription());

            this.constellationRepository.save(constellation);

            sb.append(String.format("Successfully imported constellation %s - %s",
                            constellation.getName(),
                            constellation.getDescription()))
                    .append(System.lineSeparator());
        }

        return sb.toString().trim();
    }
}