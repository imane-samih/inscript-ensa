-- Inscript'ENSA, TP 2 : base de données des modules.
-- À exécuter dans phpMyAdmin (onglet SQL) ou en ligne de commande avec un compte administrateur :
--   C:\xampp\mysql\bin\mysql.exe -u root < sql/inscript_ensa.sql

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS inscript_ensa
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE inscript_ensa;

DROP TABLE IF EXISTS module;
CREATE TABLE module (
    code      VARCHAR(10)  NOT NULL PRIMARY KEY,
    intitule  VARCHAR(200) NOT NULL,
    filiere   VARCHAR(10)  NOT NULL,
    semestre  INT          NOT NULL,
    places    INT          NOT NULL
);

-- Les données de départ, les mêmes pour tous les groupes
INSERT INTO module (code, intitule, filiere, semestre, places) VALUES
    ('M231', 'Technologie Jakarta EE et frameworks avancés', 'GI', 3, 40),
    ('M232', 'Bases de données avancées et NoSQL',           'GI', 3, 35),
    ('M233', 'Réseaux et sécurité',                          'GI', 3, 0),
    ('M241', 'Intelligence artificielle',                    'GI', 4, 30),
    ('M311', 'Mécanique des fluides',                        'GM', 3, 25),
    ('M312', 'Conception assistée par ordinateur',           'GM', 3, 20);

-- Un utilisateur dédié, qui ne peut que lire et écrire dans cette base
CREATE USER IF NOT EXISTS 'inscript'@'localhost' IDENTIFIED BY 'inscript2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON inscript_ensa.* TO 'inscript'@'localhost';
FLUSH PRIVILEGES;
