-- TP 3, étape 1.2 : les mots de passe des étudiants, à exécuter en root
-- (l'utilisateur inscript n'a pas le droit de modifier une table).
-- C'est la dernière version où ils sont en clair.
USE inscript_ensa;
ALTER TABLE etudiant ADD mot_de_passe VARCHAR(100) NOT NULL DEFAULT '';
UPDATE etudiant SET mot_de_passe = 'salma2026'   WHERE cne = 'D130000101';
UPDATE etudiant SET mot_de_passe = 'ahmed2026'   WHERE cne = 'D130000102';
UPDATE etudiant SET mot_de_passe = 'youssef2026' WHERE cne = 'D130000103';
UPDATE etudiant SET mot_de_passe = 'hajar2026'   WHERE cne = 'D130000104';
