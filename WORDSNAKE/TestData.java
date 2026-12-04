import java.util.ArrayList;

public class TestData {

    public static void main(String[] args) {

        ArrayList<DataManager.WordData> words =
                DataManager.loadWords();

        System.out.println("\n===== WORD LIBRARY =====");

        for (DataManager.WordData item : words) {

            System.out.println("Word: " + item.word);
            System.out.println("Category: " + item.category);
            System.out.println("Language: " + item.language);
            System.out.println("Clue: " + item.clue);
            System.out.println("Definition: " + item.definition);
            System.out.println("-------------------------");
        }
    }
}
