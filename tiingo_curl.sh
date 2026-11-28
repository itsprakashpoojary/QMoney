#!/usr/bin/env bash
set -euo pipefail

: "${TIINGO_API_TOKEN:?Set TIINGO_API_TOKEN in your environment before running this script}"

START_DATE="${START_DATE:-2023-01-01}"
END_DATE="${END_DATE:-2023-11-07}"

for SYMBOL in GOOGL AAPL; do
  echo "Fetching historical prices for ${SYMBOL}..."
  curl --fail --silent --show-error \
    -H "Authorization: Token ${TIINGO_API_TOKEN}" \
    "https://api.tiingo.com/tiingo/daily/${SYMBOL}/prices?startDate=${START_DATE}&endDate=${END_DATE}"
  echo
done
