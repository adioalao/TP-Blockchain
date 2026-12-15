package utils;

public class OutputDisplay {

    // static : pas besoin de créer un objet pour l'appeler,
    // on écrit OutputDisplay.displayTableau(...).
    public static void displayLineSeparator(int size) {
        System.out.println("-".repeat(size));
    }

    public static void displayTableau(String[][] data) {
        // À tester EN PREMIER : sur un tableau vide, data[0] plus bas planterait.
        if (data.length == 0) {
            return;
        }

        // Une largeur par COLONNE : data[0].length cases.
        int[] colSize = new int[data[0].length];
        for (int j = 0; j < colSize.length; j++) {
            for (int i = 0; i < data.length; i++) {
                colSize[j] = Math.max(colSize[j], data[i][j].length());
            }
        }

        // Largeur totale : le "| " initial, puis chaque colonne suivie d'un " |".
        int size = 2;
        for (int j = 0; j < colSize.length; j++) {
            size += colSize[j] + 3;
        }

        for (int i = 0; i < data.length; i++) {
            displayLineSeparator(size);

            // row est déclaré DANS la boucle : il repart de "|" à chaque ligne.
            String row = "| ";
            for (int j = 0; j < colSize.length; j++) {
                // On complète avec des espaces jusqu'à la largeur de la colonne.
                // C'est ce qui aligne les "|" entre les lignes.
                int manque = colSize[j] - data[i][j].length();
                row += " " + data[i][j] + " ".repeat(manque) + " |";
            }
            System.out.println(row);
        }

        displayLineSeparator(size);
    }
}
