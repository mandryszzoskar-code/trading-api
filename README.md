# Trading System Backend

Backend systemu tradingowego w Java 21+ z REST API i Amazon DynamoDB. Umożliwia:
- przeglądanie listy dostępnych aktywów
- składanie zamówień zakupu
- podgląd portfela użytkownika

## Wymagania

- Java 21+
- Maven 3.8+
- Docker (dla DynamoDB Local)

## Uruchomienie lokalne

### 1. Uruchom DynamoDB Local

```bash
docker run -p 8000:8000 amazon/dynamodb-local
```

DynamoDB Local będzie dostępny pod adresem `http://localhost:8000`.

### 2. Uruchom aplikację

```bash
mvn spring-boot:run
```

Aplikacja startuje na porcie 8080.

### 3. Testowanie API

**Lista aktywów:**
```bash
curl http://localhost:8080/assets
```

**Złożenie zamówienia:**
```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "assets": [
      {"symbol": "AAPL", "quantity": 5},
      {"symbol": "MSFT", "quantity": 2}
    ]
  }'
```

**Portfel użytkownika:**
```bash
curl http://localhost:8080/portfolio/user-123
```

**Uwaga:** Portfel uwzględnia wyłącznie pozycje z zamówień o statusie `COMPLETED`. Nowe zamówienia otrzymują status `ACCEPTED`. Aby zobaczyć dane w portfelu, należy ręcznie zaktualizować status pozycji w DynamoDB na `COMPLETED` (np. przez AWS CLI lub konsolę):

```bash
aws dynamodb update-item \
  --table-name order_items \
  --key '{"userId": {"S": "user-123"}, "orderIdSymbol": {"S": "<orderId>#AAPL"}}' \
  --update-expression "SET #s = :status" \
  --expression-attribute-names '{"#s": "status"}' \
  --expression-attribute-values '{":status": {"S": "COMPLETED"}}' \
  --endpoint-url http://localhost:8000
```

## Uruchomienie testów

```bash
mvn test
```

## API Endpoints

| Metoda | Ścieżka | Opis |
|--------|---------|------|
| GET | /assets | Lista dostępnych aktywów |
| POST | /orders | Złożenie zamówienia zakupu |
| GET | /portfolio/{userId} | Portfel użytkownika |

## Kody błędów HTTP

- **400 Bad Request** – błędy walidacji (duplikaty symboli, quantity ≤ 0, > 300 aktywów)
- **404 Not Found** – symbol aktywa nie istnieje w systemie
- **500 Internal Server Error** – nieoczekiwany błąd serwera

## Konfiguracja

Plik `application.yml`:
- `amazon.dynamodb.endpoint` – adres DynamoDB Local (domyślnie `http://localhost:8000`)
- `amazon.dynamodb.region` – region AWS (domyślnie `us-east-1`)
- `aws.access-key-id`, `aws.secret-access-key` – dummy credentials dla DynamoDB Local
- `trading.price-simulation.enabled` – włączenie symulacji cen (domyślnie `true`)
- `trading.price-simulation.interval-ms` – interwał aktualizacji cen w ms (domyślnie 60000)

## Decyzje i kompromisy

- **PK=userId w order_items:** Umożliwia wydajne zapytania portfela bez GSI. GSI `orderId-index` zachowuje możliwość aktualizacji statusu zamówienia.
- **Snapshot ceny:** Cena zapisywana przy złożeniu zamówienia; zmiany cen nie wpływają na historyczne zamówienia.
- **TransactWriteItems:** Gwarantuje atomowość – przy błędzie walidacji nie zapisujemy żadnej pozycji.
- **Symulacja cen:** Scheduler aktualizuje ceny w tabeli `assets` co 60 sekund (losowa zmiana ±5%). Można wyłączyć przez `trading.price-simulation.enabled=false`.

Szczegółowy opis decyzji architektonicznych: [DECISIONS.md](DECISIONS.md)

## Wydajność i współbieżność

- **Złożenie zamówienia:** jeden odczyt katalogu (`getAvailableAssets`) zamiast osobnego `getAsset` na symbol – spójny snapshot cen i brak N+1 przy walidacji.
- **Portfel i lista aktywów:** zapytania DynamoDB z paginacją (`LastEvaluatedKey`), pełny zbiór wyników bez ucinania przy dużych danych.
- **Symulacja cen:** `BatchWriteItem` w paczkach po 25, retry dla `unprocessedItems`; `fixedDelay` zapobiega nakładaniu się ticków schedulera.
- **Wątki:** `DynamoDbClient` jest thread-safe; `OrderServiceImpl` bezstanowy; scheduler na jednym wątku (`SchedulingConfig`).
