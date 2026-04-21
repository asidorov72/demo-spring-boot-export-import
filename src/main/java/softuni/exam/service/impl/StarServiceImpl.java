package softuni.exam.service.impl;

import com.google.gson.Gson;
import org.springframework.stereotype.Service;
import softuni.exam.models.dto.ImportStarDTO;
import softuni.exam.models.entity.Constellation;
import softuni.exam.models.entity.Star;
import softuni.exam.models.entity.StarType;
import softuni.exam.repository.ConstellationRepository;
import softuni.exam.repository.StarRepository;
import softuni.exam.service.StarService;
import softuni.exam.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Service
public class StarServiceImpl implements StarService {

    private static final String STARS_FILE_PATH = "src/main/resources/files/json/stars.json";
    private final StarRepository starRepository;
    private final ConstellationRepository constellationRepository;
    private final Gson gson;
    private final ValidationUtil validationUtil;

    public StarServiceImpl(StarRepository starRepository, ConstellationRepository constellationRepository, Gson gson, ValidationUtil validationUtil) {
        this.starRepository = starRepository;
        this.constellationRepository = constellationRepository;
        this.gson = gson;
        this.validationUtil = validationUtil;
    }

    @Override
    public boolean areImported() {
        return this.starRepository.count() > 0;
    }

    @Override
    public String readStarsFileContent() throws IOException {
        return Files.readString(Path.of(STARS_FILE_PATH));
    }

    @Override
    public String importStars() throws IOException {
        StringBuilder sb = new StringBuilder();

        ImportStarDTO[] starImportDTOS =
                this.gson.fromJson(readStarsFileContent(), ImportStarDTO[].class);

        for (ImportStarDTO starImportDTO : starImportDTOS) {
            boolean isValid = this.validationUtil.isValid(starImportDTO)
                    && !this.starRepository.existsByName(starImportDTO.getName());

            if (!isValid) {
                sb.append("Invalid star").append(System.lineSeparator());
                continue;
            }

            Optional<Constellation> optionalConstellation =
                    this.constellationRepository.findById(starImportDTO.getConstellation());

            if (optionalConstellation.isEmpty()) {
                sb.append("Invalid star").append(System.lineSeparator());
                continue;
            }

            StarType starType;
            try {
                starType = StarType.valueOf(starImportDTO.getStarType());
            } catch (Exception e) {
                sb.append("Invalid star").append(System.lineSeparator());
                continue;
            }

            Star star = new Star();
            star.setName(starImportDTO.getName());
            star.setLightYears(starImportDTO.getLightYears());
            star.setDescription(starImportDTO.getDescription());
            star.setStarType(starType);
            star.setConstellation(optionalConstellation.get());

            this.starRepository.save(star);

            sb.append(String.format("Successfully imported star %s - %.2f light years",
                            star.getName(),
                            star.getLightYears()))
                    .append(System.lineSeparator());
        }

        return sb.toString().trim();
    }

    @Override
    public String exportStars() {
        StringBuilder sb = new StringBuilder();

        List<Star> stars = starRepository.findAllRedGiantNotObserved();

        stars.forEach(star -> {
            sb.append(String.format("Star: %s", star.getName()))
                    .append(System.lineSeparator());
            sb.append(String.format("   *Distance: %.2f light years", star.getLightYears()))
                    .append(System.lineSeparator());
            sb.append(String.format("   **Description: %s", star.getDescription()))
                    .append(System.lineSeparator());
            sb.append(String.format("   ***Constellation: %s", star.getConstellation().getName()))
                    .append(System.lineSeparator());
        });

        return sb.toString().trim();
    }
}