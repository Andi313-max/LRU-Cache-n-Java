# LRU Cache në Java

Implementim i politikës Least Recently Used me `get` dhe `put` në kohë mesatare
të amortizuar O(1), duke përdorur `HashMap` dhe një listë të lidhur dyfishe.
Projekt grupor, Algoritme të Avancuara dhe Struktura të Dhënash.

## Anëtarët
- Sotiraq Xhaxha
- Andi Ruci

## Arkitektura

```mermaid
flowchart LR
    Demo[Main] --> API[Cache]
    Bench[Benchmark] --> API
    Generator[WorkloadGenerator] --> Bench
    API --> LRU[LRUCache]
    API --> Linked[LinkedHashMapCache]
    API --> FIFO[FIFOCache]
    LRU --> Map[HashMap i çelësave]
    LRU --> List[Listë dyfishe e nyjeve]
```

[Skica e projektit në Figma](https://www.figma.com/design/c70qc438xkjs6nViSHN4NV/Untitled?node-id=0-1&t=oAdKXgUqfyAI5aTh-1)

## Dokumentet e dorëzimit

- [Raporti i projektit](Dokumentimi_LRU_Cache%20%282%29.docx)
- [Prezantimi për mbrojtje](Prezantimi_LRU_Cache.pptx)
- [Regjistri i kontributeve](KONTRIBUTET.md)

## Struktura
- `src/Cache.java`: ndërfaqja (`get`, `put`, `size`).
- `src/LRUCache.java`: implementimi me `HashMap` dhe listë dyfishe.
- `src/Node.java`: nyja e brendshme e listës.
- `src/Main.java`: demonstrimi me kapacitet 3.
- `src/FIFOCache.java` dhe `src/LinkedHashMapCache.java`: variantet e krahasimit.
- `src/WorkloadGenerator.java`: kërkesat Zipf, uniform dhe skanim sekuencial me seed fiks.
- `src/Benchmark.java`: matja e hit ratio dhe e kohës për kërkesë.
- `test/LRUCacheTest.java` dhe `test/ComparisonTest.java`: testet automatike pa varësi të jashtme.
- `data/`: 1000 kërkesat e para të çdo workload-i, si shembull.
- `results/`: matjet e papërpunuara, përmbledhja dhe grafikët.
- `scripts/plot.py`: vizatimi i grafikëve nga `results/summary.csv`.

## Kompilimi dhe ekzekutimi

Nevojitet JDK 8 ose më i ri, me `java` dhe `javac` në PATH.
Nga dosja kryesore e projektit, në PowerShell ose terminal:

```powershell
javac -encoding UTF-8 -d out src/*.java test/*.java
java -cp out Main
java -cp out LRUCacheTest
java -cp out ComparisonTest
```

Dalja e demonstrimit:

```text
get(1) = 10
get(2) = -1
get(4) = 40
size = 3
```

Leximi i çelësit `1` e bën atë më të përdorurin së fundi. Shtimi i çelësit `4`
largon çelësin `2`, i cili ka mbetur pa u përdorur për kohën më të gjatë.

## Kontrata dhe kufizimet

- Ndërfaqja `Cache` përdor çelësa `int` jo-negativë dhe vlera `int`.
- Kapaciteti duhet të jetë pozitiv; kapaciteti i pavlefshëm ose çelësi negativ
  shkakton `IllegalArgumentException`.
- `get` kthen `-1` kur çelësi mungon. Edhe vlera `-1` mund të ruhet, prandaj vetëm
  rezultati i `get` nuk e dallon atë nga një mungesë.
- Në variantet LRU, leximi i suksesshëm dhe çdo `put` e shënojnë hyrjen si të
  përdorurën më së fundi. Në FIFO, rendi përcaktohet nga futja fillestare.
  Përditësimi i një çelësi ekzistues ruan madhësinë në të tria variantet.
- Cache-i përdoret nga një thread, ruhet vetëm në memorie dhe zë O(kapacitet) hapësirë.

Testet mbulojnë cache-in bosh, rendin LRU, përditësimet, leximet pa rezultat,
kapacitetin 1 dhe hyrjet e pavlefshme. Krahasimi me `LinkedHashMap` në rend aksesi
verifikon edhe 50 000 operacione me seed fiks në pesë kapacitete. `ComparisonTest`
kontrollon FIFO-n, gjeneratorin dhe numërimin e hit-eve me shembuj të llogaritur me dorë.

## Eksperimentet

```powershell
java -Xms2g -Xmx2g -cp out Benchmark
java -cp out WorkloadGenerator
python -m pip install matplotlib
python scripts/plot.py
```

`Benchmark` zgjat rreth një minutë dhe mbishkruan `results/raw.csv` dhe
`results/summary.csv`. `WorkloadGenerator` rikrijon shembujt në `data/`.
Grafikët kërkojnë Python me `matplotlib`; kodi Java nuk ka varësi.

Çdo workload ka 1 000 000 kërkesa mbi 100 000 çelësa (seed 2026, Zipf me s = 1,0).
Kapacitetet janë 100, 1 000, 10 000 dhe 50 000 hyrje.
Një kërkesë është `get` dhe, kur çelësi mungon, `put`. Pas 5 kalimeve ngrohjeje të JVM-së,
çdo kombinim matet 10 herë me një cache bosh. `raw.csv` ruan 360 matjet.
`summary.csv` ruan hit ratio, medianën, minimumin dhe maksimumin për 36 kombinimet.

![Hit ratio sipas kapacitetit](results/hit-ratio.png)

![Koha mediane për kërkesë](results/time.png)

Matjet e ruajtura në commit-in `ef75eb3` u morën me JDK Temurin 25.0.5.1,
AMD Ryzen 5 7235HS, 24 GB RAM dhe Windows 11.

- **Zipf:** LRU ka hit ratio 1,7 deri në 4,1 pikë përqindjeje më të lartë se FIFO.
- **Uniform:** LRU dhe FIFO janë praktikisht të barabarta, sepse nuk ka lokalitet kohor.
- **Skanim sekuencial:** hit ratio është 0% për të gjitha, sepse çdo çelës largohet
  para se të kërkohet përsëri.
- **Koha:** `LRUCache` ka të njëjtin hit ratio si `LinkedHashMap`, por është 15 deri në 29%
  më i ngadaltë. FIFO është më i shpejti në kapacitetin 50 000 te Zipf dhe uniform.

Kohët varen nga pajisja dhe nuk përfshijnë ngarkimin e të dhënave pas një mungese.
Hit ratio riprodhohet saktësisht me të njëjtin seed.
