# Sudan city coordinate review

- Coordinate system: WGS84 decimal degrees; timezone: `Africa/Khartoum`.
- The 54-entry selector remains 18 states × 3 towns.
- A bounds/uniqueness/time-zone validator is run as part of unit tests.
- Major administrative centres were cross-checked against the UK Permanent Committee on Geographical Names (PCGN), *Sudan Toponymic Factfile*, Edition 2 (October 2024), page 4: https://www.ecoi.net/en/file/local/2136774/Sudan_Toponymic_Factfile.pdf
- Additional station coordinates were checked against ACMAD Sudan station metadata: https://rcc.acmad.org/metadatasudan.php
- Al Hasahisa town centre: 14.73972, 33.29417 (OpenStreetMap/Mapcarta town feature): https://mapcarta.com/N90187514
- Abu Jubeiha town centre corrected to 11.4562, 31.2285 (GeoNames place record): https://www.geonames.org/380757
- Secondary-town spot checks: Kutum, Mellit, Tulus, Buram and Hayya were compared with their GeoNames/OpenStreetMap town features; the catalog values agree at the displayed precision: https://www.geonames.org/371745 ; https://mapcarta.com/13086040 ; https://mapcarta.com/N2585974793 ; https://www.geonames.org/377108 ; https://mapcarta.com/13093474
- PCGN supplies official administrative-centre positions for principal cities, not every small town in the 54-city selector. Other secondary-town points are range-checked but are not represented as individually surveyed or independently confirmed to survey-grade accuracy. Their coordinates are town-centre approximations.
