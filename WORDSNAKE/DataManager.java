import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class DataManager {

    public static class WordData {
        String word;
        String category;
        String language;
        String clue;
        String definition;

        public WordData(String word, String category,
                        String language, String clue,
                        String definition) {

            this.word = word;
            this.category = category;
            this.language = language;
            this.clue = clue;
            this.definition = definition;
        }
    }

    public static ArrayList<WordData> loadWords() {

        ArrayList<WordData> words = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream("words.csv"),
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {

                // Remove a possible invisible BOM character and spaces
                line = line.replace("\uFEFF", "").trim();

                // Skip blank lines (even at the top of the file)
                if (line.isEmpty()) {
                    continue;
                }

                // Skip the header row, wherever it appears
                if (line.toLowerCase().startsWith("word,")) {
                    continue;
                }

                String[] data = line.split(",", 5);

                if (data.length != 5) {
                    System.out.println("Skipping malformed line: " + line);
                    continue;
                }

                String word = data[0].trim().toUpperCase();

                if (!isValidWord(word)) {
                    System.out.println("Skipping invalid word: " + word);
                    continue;
                }

                words.add(new WordData(
                    word,
                    data[1].trim(),
                    data[2].trim(),
                    data[3].trim(),
                    data[4].trim()
                ));
            }

            System.out.println("Words loaded: " + words.size());

        } catch (Exception e) {
            System.out.println("Error loading words.csv: " + e.getMessage());
        }

        return words;
    }

    // A playable word must contain letters only (no spaces or symbols)
    private static boolean isValidWord(String word) {
        if (word.isEmpty()) {
            return false;
        }

        for (int i = 0; i < word.length(); i++) {
            if (!Character.isLetter(word.charAt(i))) {
                return false;
            }
        }

        return true;
    }
}