@echo off
chcp 65001 >nul
set API=http://localhost:8080/inscript/api
set NOUVEAU={\"code\":\"M299\",\"intitule\":\"Module de test API\",\"filiere\":\"GI\",\"semestre\":4,\"places\":10}
set M9={\"code\":\"m9\",\"intitule\":\"Module de test API\",\"filiere\":\"GI\",\"semestre\":4,\"places\":10}

echo ##### 01 GET modules?filiere=GI
curl -s -i %API%/modules?filiere=GI
echo.
echo ##### 02 GET modules/Z999
curl -s -i %API%/modules/Z999
echo.
echo ##### 03 POST modules sans -u
curl -s -i -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules
echo.
echo ##### 04 POST modules Salma
curl -s -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules
echo.
echo ##### 05 POST modules admin
curl -s -i -u admin:admin2026 -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules
echo.
echo ##### 06 POST modules admin, une seconde fois
curl -s -i -u admin:admin2026 -X POST -H "Content-Type: application/json" -d "%NOUVEAU%" %API%/modules
echo.
echo ##### 07 POST modules admin, code m9
curl -s -i -u admin:admin2026 -X POST -H "Content-Type: application/json" -d "%M9%" %API%/modules
echo.
echo ##### 08 DELETE modules/M299 admin
curl -s -i -u admin:admin2026 -X DELETE %API%/modules/M299
echo.
echo ##### 09 DELETE modules/M299 admin, une seconde fois
curl -s -i -u admin:admin2026 -X DELETE %API%/modules/M299
echo.
echo ##### 10 GET etudiants/D130000103/inscriptions Youssef
curl -s -i -u D130000103:youssef2026 %API%/etudiants/D130000103/inscriptions
echo.
echo ##### 11 GET etudiants/D130000103/inscriptions Salma
curl -s -i -u D130000101:salma2026 %API%/etudiants/D130000103/inscriptions
echo.
echo ##### 12 GET etudiants/XXX/inscriptions admin
curl -s -i -u admin:admin2026 %API%/etudiants/XXX/inscriptions
echo.
echo ##### 13 POST inscriptions Salma M231
curl -s -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000101\",\"code\":\"M231\"}" %API%/inscriptions
echo.
echo ##### 14 POST inscriptions Salma pour Youssef
curl -s -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000103\",\"code\":\"M231\"}" %API%/inscriptions
echo.
echo ##### 15 DELETE inscriptions/D130000101/M231 sans -u
curl -s -i -X DELETE %API%/inscriptions/D130000101/M231
echo.
echo ##### 16 DELETE inscriptions/D130000101/M231 admin
curl -s -i -u admin:admin2026 -X DELETE %API%/inscriptions/D130000101/M231
echo.
echo ##### 17 DELETE inscriptions/D130000101/M231 admin, une seconde fois
curl -s -i -u admin:admin2026 -X DELETE %API%/inscriptions/D130000101/M231
echo.
echo ##### 18 (etape 2) POST inscriptions Salma M233
curl -s -i -u D130000101:salma2026 -X POST -H "Content-Type: application/json" -d "{\"cne\":\"D130000101\",\"code\":\"M233\"}" %API%/inscriptions
echo.
