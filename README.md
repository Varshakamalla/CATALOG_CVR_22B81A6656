# Catalog Placements Polynomial Secret Finder

## Overview
This Java program reads a polynomial root dataset in JSON format from a file named `input.json`. Each root is represented as an \((x, y)\) pair, where \(y\) is encoded in a given base. The program decodes these \(y\) values, constructs a system of equations, and solves for the polynomial coefficients using Gaussian elimination.

The main goal is to find the secret constant \(a_0\) — the constant term of the polynomial — which is considered the secret key.

## Features
- Parses polynomial roots from a JSON file without using any external JSON libraries.
- Supports decoding \(y\)-values from various bases (2 to 16).
- Uses high precision arithmetic (`BigDecimal`) to handle large numbers and precise polynomial solving.
- Implements Gaussian elimination for solving the linear system representing polynomial interpolation.
- Outputs the full set of polynomial coefficients.
- Prints the secret constant \(a_0\) as the final secret key.
- Verifies calculated polynomial values against original data points.

## Input Format
The input JSON file (`input.json`) contains:

- A `"keys"` object with:
  - `n`: Number of roots provided.
  - `k`: Minimum roots required (polynomial degree + 1).
- Root objects keyed by their \(x\) values, each containing:
  - `"base"`: Base of the encoded \(y\) value.
  - `"value"`: Encoded \(y\) value string.

### Example:
```json
{
  "keys": { "n": 4, "k": 3 },
  "1": { "base": "10", "value": "4" },
  "2": { "base": "2", "value": "111" },
  "3": { "base": "10", "value": "12" }
}

