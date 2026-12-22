CREATE USER 'finanzen_app'@'localhost'
IDENTIFIED VIA mysql_native_password
USING PASSWORD('DEIN_PASSWORT');

GRANT SELECT, INSERT, UPDATE, DELETE
ON finanzen.*
TO 'finanzen_app'@'localhost';