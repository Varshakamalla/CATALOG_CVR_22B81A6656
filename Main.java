// import java.io.*;
// import java.math.BigDecimal;
// import java.math.BigInteger;
// import java.util.*;

// public class Main {

//     // Convert string from any base to BigInteger
//     public static BigInteger convertToBigInteger(String value, int base) {
//         return new BigInteger(value, base);
//     }

//     // Lagrange interpolation at x = 0 for BigIntegers
//     public static BigInteger lagrangeAtZero(List<Integer> x, List<BigInteger> y) {
//         int k = x.size();
//         BigDecimal result = BigDecimal.ZERO;

//         for (int i = 0; i < k; i++) {
//             BigDecimal term = new BigDecimal(y.get(i));
//             for (int j = 0; j < k; j++) {
//                 if (i != j) {
//                     BigDecimal num = new BigDecimal(-x.get(j));
//                     BigDecimal den = new BigDecimal(x.get(i) - x.get(j));
//                     term = term.multiply(num.divide(den, 50, BigDecimal.ROUND_HALF_UP));
//                 }
//             }
//             result = result.add(term);
//         }

//         return result.setScale(0, BigDecimal.ROUND_HALF_UP).toBigInteger();
//     }

//     public static void main(String[] args) throws IOException {
//         BufferedReader reader = new BufferedReader(new FileReader("input2.json"));
//         StringBuilder jsonText = new StringBuilder();
//         String line;
//         while ((line = reader.readLine()) != null) {
//             jsonText.append(line.trim());
//         }
//         reader.close();

//         String raw = jsonText.toString();

//         int n = Integer.parseInt(raw.split("\"n\"\\s*:\\s*")[1].split(",")[0].trim());
//         int k = Integer.parseInt(raw.split("\"k\"\\s*:\\s*")[1].split("}")[0].trim());

//         List<Integer> xList = new ArrayList<>();
//         List<BigInteger> yList = new ArrayList<>();

//         int count = 0;

//         for (int i = 1; i <= 100 && count < k; i++) {
//             String key = "\"" + i + "\"";
//             if (!raw.contains(key)) continue;

//             String[] keySplit = raw.split(key + "\\s*:\\s*\\{")[1].split("}")[0].split(",");

//             int base = Integer.parseInt(keySplit[0].split(":")[1].replaceAll("\"", "").trim());
//             String value = keySplit[1].split(":")[1].replaceAll("\"", "").trim();

//             BigInteger decoded = convertToBigInteger(value, base);

//             xList.add(i);
//             yList.add(decoded);
//             System.out.println("Root: (" + i + ", " + decoded + ")");
//             count++;
//         }

//         BigInteger secretC = lagrangeAtZero(xList, yList);
//         System.out.println("Secret (C) = " + secretC);
//     }
// }

import java.io.*;
import java.math.*;
import java.util.*;

public class Main {
    static final MathContext MC = new MathContext(50); // High precision for BigDecimal

    public static void main(String[] args) throws Exception {
        String filename = "input2.json";
        String content = readFile(filename);

        // Manual minimal JSON parsing
        // Extract "keys" n and k
        int n = extractInt(extractValue(content, "\"n\""));
        int k = extractInt(extractValue(content, "\"k\""));

        // Parse roots (x,y) pairs: keys are x values (integers), values have base and encoded y
        // Store only k roots as per problem (minimum required)
        List<BigDecimal> xValues = new ArrayList<>();
        List<BigDecimal> yValues = new ArrayList<>();

        for (int i = 0, found = 0; found < k && i < 1000; i++) {
            String keyStr = "\"" + i + "\"";
            if (!content.contains(keyStr)) continue;

            String objStr = extractObject(content, keyStr);
            if (objStr == null) continue;

            // x = i
            BigDecimal x = BigDecimal.valueOf(i);

            String baseStr = extractValue(objStr, "\"base\"");
            String valueStr = extractValue(objStr, "\"value\"");

            int base = Integer.parseInt(baseStr.trim());
            BigInteger yBigInt = decodeBase(valueStr.trim(), base);
            BigDecimal y = new BigDecimal(yBigInt);

            xValues.add(x);
            yValues.add(y);

            found++;
        }

        if (xValues.size() < k) {
            System.out.println("Not enough roots to solve polynomial: needed " + k + ", found " + xValues.size());
            return;
        }

        // Build Vandermonde matrix and solve
        BigDecimal[][] matrix = new BigDecimal[k][k];
        BigDecimal[] vector = new BigDecimal[k];

        for (int i = 0; i < k; i++) {
            BigDecimal x = xValues.get(i);
            BigDecimal y = yValues.get(i);
            vector[i] = y;
            for (int j = 0; j < k; j++) {
                matrix[i][j] = x.pow(j, MC);
            }
        }

        BigDecimal[] coefficients = gaussianElimination(matrix, vector);

        // Print coefficients
        System.out.println("Polynomial coefficients:");
        for (int i = 0; i < coefficients.length; i++) {
            System.out.println("a[" + i + "] = " + coefficients[i].toPlainString());
        }

        // Secret constant C = coefficient for x^0 (constant term)
        System.out.println("\nSecret constant C = " + coefficients[0].toPlainString());

        // Verification
        System.out.println("\nVerification:");
        for (int i = 0; i < k; i++) {
            BigDecimal x = xValues.get(i);
            BigDecimal yOriginal = yValues.get(i);
            BigDecimal yCalc = BigDecimal.ZERO;
            for (int j = 0; j < coefficients.length; j++) {
                yCalc = yCalc.add(coefficients[j].multiply(x.pow(j, MC), MC), MC);
            }
            System.out.println("x=" + x.toPlainString() +
                    ", original y=" + yOriginal.toPlainString() +
                    ", calculated y=" + yCalc.toPlainString() +
                    ", match=" + (yCalc.compareTo(yOriginal) == 0));
        }
    }

    // Reads whole file content as String
    static String readFile(String filename) throws IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new FileReader(filename));
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line.trim());
        }
        br.close();
        return sb.toString();
    }

    // Extracts the value corresponding to a JSON key (assumes format "key": value or "key":"value")
    // Returns the value string without quotes or braces.
    static String extractValue(String json, String key) {
        int idx = json.indexOf(key);
        if (idx == -1) return null;
        int colon = json.indexOf(":", idx);
        if (colon == -1) return null;
        int start = colon + 1;

        // Skip whitespace
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\n')) start++;

        char c = json.charAt(start);

        if (c == '"') { // value is string
            int end = json.indexOf("\"", start + 1);
            if (end == -1) return null;
            return json.substring(start + 1, end);
        } else { // value is number or boolean or object
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
            return json.substring(start, end).trim();
        }
    }

    // Extracts the JSON object string for a key, e.g. for key "3", returns { ... }
    static String extractObject(String json, String key) {
        int idx = json.indexOf(key);
        if (idx == -1) return null;
        int start = json.indexOf("{", idx);
        if (start == -1) return null;

        int braceCount = 0;
        int end = start;
        for (; end < json.length(); end++) {
            if (json.charAt(end) == '{') braceCount++;
            else if (json.charAt(end) == '}') braceCount--;
            if (braceCount == 0) break;
        }
        if (braceCount != 0) return null;

        return json.substring(start, end + 1);
    }

    // Cleans a string and extracts only digits for integer parsing
    static int extractInt(String s) {
        if (s == null) return -1;
        String cleaned = s.replaceAll("[^0-9]", "");
        return Integer.parseInt(cleaned);
    }

    // Decodes a string number (value) from given base to BigInteger
    static BigInteger decodeBase(String value, int base) {
        String digits = "0123456789abcdef";
        value = value.toLowerCase();
        BigInteger result = BigInteger.ZERO;
        BigInteger baseBig = BigInteger.valueOf(base);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int digit = digits.indexOf(c);
            if (digit == -1 || digit >= base) {
                throw new IllegalArgumentException("Invalid digit '" + c + "' for base " + base);
            }
            result = result.multiply(baseBig).add(BigInteger.valueOf(digit));
        }
        return result;
    }

    // Solves linear system Ax = b using Gaussian elimination with BigDecimal
    static BigDecimal[] gaussianElimination(BigDecimal[][] A, BigDecimal[] b) {
        int n = b.length;

        for (int p = 0; p < n; p++) {
            // Find pivot row
            int max = p;
            for (int i = p + 1; i < n; i++) {
                if (A[i][p].abs().compareTo(A[max][p].abs()) > 0) max = i;
            }
            // Swap rows in A
            BigDecimal[] temp = A[p];
            A[p] = A[max];
            A[max] = temp;
            // Swap corresponding b values
            BigDecimal t = b[p];
            b[p] = b[max];
            b[max] = t;

            // Pivot element must not be zero
            if (A[p][p].compareTo(BigDecimal.ZERO) == 0) {
                throw new ArithmeticException("Matrix is singular or nearly singular");
            }

            // Normalize pivot row
            for (int j = p + 1; j < n; j++) {
                A[p][j] = A[p][j].divide(A[p][p], MC);
            }
            b[p] = b[p].divide(A[p][p], MC);
            A[p][p] = BigDecimal.ONE;

            // Eliminate below
            for (int i = p + 1; i < n; i++) {
                BigDecimal factor = A[i][p];
                for (int j = p + 1; j < n; j++) {
                    A[i][j] = A[i][j].subtract(factor.multiply(A[p][j], MC), MC);
                }
                b[i] = b[i].subtract(factor.multiply(b[p], MC), MC);
                A[i][p] = BigDecimal.ZERO;
            }
        }

        // Back substitution
        BigDecimal[] x = new BigDecimal[n];
        for (int i = n - 1; i >= 0; i--) {
            BigDecimal sum = BigDecimal.ZERO;
            for (int j = i + 1; j < n; j++) {
                sum = sum.add(A[i][j].multiply(x[j], MC), MC);
            }
            x[i] = b[i].subtract(sum, MC);
        }
        return x;
    }
}
