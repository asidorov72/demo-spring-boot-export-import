package softuni.exam.service.impl;

import com.google.gson.Gson;
import org.springframework.stereotype.Service;
import softuni.exam.models.dto.ImportAstronomerDTO;
import softuni.exam.models.entity.Astronomer;
import softuni.exam.models.entity.Star;
import softuni.exam.repository.AstronomerRepository;
import softuni.exam.repository.StarRepository;
import softuni.exam.service.AstronomerService;
import softuni.exam.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Optional;

@Service
public class AstronomerServiceImpl implements AstronomerService {

    private static final String ASTRONOMERS_FILE_PATH = "src/main/resources/files/json/astronomers.json";
    private final AstronomerRepository astronomerRepository;
    private final StarRepository starRepository;
    private final Gson gson;
    private final ValidationUtil validationUtil;

    public AstronomerServiceImpl(AstronomerRepository astronomerRepository, StarRepository starRepository, Gson gson, ValidationUtil validationUtil) {
        this.astronomerRepository = astronomerRepository;
        this.starRepository = starRepository;
        this.gson = gson;
        this.validationUtil = validationUtil;
    }

    @Override
    public boolean areImported() {
        return astronomerRepository.count() > 0;
    }

    @Override
    public String readAstronomersFromFile() throws IOException {
        return Files.readString(Path.of(ASTRONOMERS_FILE_PATH));
    }

    @Override
    public String importAstronomers() throws IOException {
        StringBuilder sb = new StringBuilder();

        ImportAstronomerDTO[] astronomerDTOs =
                gson.fromJson(readAstronomersFromFile(), ImportAstronomerDTO[].class);

        Arrays.stream(astronomerDTOs).forEach(dto -> {
            boolean isValid = validationUtil.isValid(dto);

            Optional<Astronomer> optionalAstronomer =
                    astronomerRepository.findByFirstNameAndLastName(dto.getFirstName(), dto.getLastName());

            Optional<Star> optionalStar = starRepository.findById(dto.getObservingStarId());

            if (!isValid || optionalAstronomer.isPresent() || optionalStar.isEmpty()) {
                sb.append("Invalid astronomer").append(System.lineSeparator());
                return;
            }

            Astronomer astronomer = new Astronomer();
            astronomer.setFirstName(dto.getFirstName());
            astronomer.setLastName(dto.getLastName());
            astronomer.setSalary(dto.getSalary());
            astronomer.setAverageObservationHours(dto.getAverageObservationHours());

            LocalDate birthday = LocalDate.parse(dto.getBirthday(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            astronomer.setBirthday(birthday);

            astronomer.setObservingStar(optionalStar.get());

            astronomerRepository.save(astronomer);

            sb.append(String.format("Successfully imported astronomer %s %s - %.2f",
                            astronomer.getFirstName(),
                            astronomer.getLastName(),
                            astronomer.getAverageObservationHours()))
                    .append(System.lineSeparator());
        });

        return sb.toString().trim();
    }

}