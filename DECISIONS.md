# Decyzje architektoniczne i kompromisy

## Architektura

### Hexagonal Architecture (Ports & Adapters)
- **Domain** – interfejsy `AssetPort`, `OrderService`, `PortfolioPort` definiują kontrakt bez zależności od infrastruktury
- **Application** – `OrderServiceImpl` orkiestruje logikę biznesową, zależy tylko od portów
- **Infrastructure** – adaptery DynamoDB implementują porty; można je zamienić na inną bazę bez zmiany domeny

### Separacja DTO
- Request/Response DTO w pakiecie `api.dto` – oddzielenie kontraktu API od modelu domenowego
- Mapowanie w kontrolerach (`toCommand`, `toResponse`) – warstwa API nie eksponuje encji domenowych

## DynamoDB

### Schemat tabel
- **assets** – PK: symbol; prosta tabela do odczytu listy i pojedynczego aktywa
- **order_items** – PK: userId, SK: orderId#symbol; GSI: orderId-index (PK: orderId, SK: symbol)

### PK=userId w order_items
- Zapytanie portfela: jeden `Query` po userId z filtrem status=COMPLETED
- Brak potrzeby GSI do odczytu portfela
- GSI `orderId-index` umożliwia późniejszą zmianę statusu zamówienia (batch update po orderId)

### TransactWriteItems
- Atomowość: albo zapisujemy wszystkie pozycje zamówienia, albo żadnej
- Przy błędzie walidacji nie zapisujemy nic – zgodnie z wymaganiami

## Walidacja

### Kolejność walidacji
1. Strukturalna (count 1–300, quantity > 0, brak duplikatów)
2. Istnienie symboli w katalogu aktywów

Walidacja strukturalna przed odwołaniami do bazy – fail-fast przy oczywistych błędach.

### OrderValidation
- Statyczna klasa narzędziowa – walidacja bez stanu
- `Function<String, Boolean> assetExists` – dependency injection dla testów (mock)

## Logowanie

- **INFO** – udane operacje biznesowe (np. złożenie zamówienia)
- **WARN** – błędy walidacji, brak zasobów (404)
- **ERROR** – nieoczekiwane wyjątki (z pełnym stack trace)

## Symulacja cen

- Scheduler co 60 s aktualizuje ceny w `assets` (±5% losowa zmiana)
- Snapshot ceny przy złożeniu zamówienia – historyczne zamówienia nie zmieniają się
- Możliwość wyłączenia: `@EnableScheduling` + `@Profile` lub warunkowy bean

## Rozszerzalność

- **Realizacja zamówień** – model danych (status ACCEPTED/COMPLETED) gotowy; można dodać worker/scheduler zmieniający status
- **Nowe źródła aktywów** – implementacja `AssetPort` dla innego providera
- **Audit** – osobna tabela lub stream DynamoDB do śledzenia zmian

## Wydajność i współbieżność

- **placeOrder:** jeden `scan` katalogu (snapshot), mapa w pamięci; brak wielokrotnych `getItem` per symbol.
- **Query/Scan:** paginacja po `lastEvaluatedKey`.
- **Scheduler cen:** `BatchWriteItem` + retry; `fixedDelay`; `ThreadPoolTaskScheduler` z pool size 1.
- **Komentarze w kodzie:** celowo usunięte – kontrakt opisany w README/DECISIONS.
