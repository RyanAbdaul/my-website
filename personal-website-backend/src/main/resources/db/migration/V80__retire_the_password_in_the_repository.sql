-- V33 and V34 made accounts with a password whose hash is written in those files, and the repository is public. V37 turned
-- one of them, ryan@bashmobarmeg.local, into an administrator. Such an account can't sign in any more, and is signed out.
-- An administrator is only changed when there is another one with a password of their own, so nobody is locked out.
UPDATE users u
SET password = 'retired', sessions_valid_from = now()
WHERE u.password = '$2a$10$SZAmEcK.0sC1.woH7laR4uqzpKy6Yi94yMn..hmMaj7o8PZni2wra'
  AND (NOT EXISTS (SELECT 1 FROM user_authorities a WHERE a.user_id = u.id AND a.authority = 'ROLE_ADMIN')
    OR EXISTS (SELECT 1 FROM users other JOIN user_authorities a ON a.user_id = other.id
               WHERE a.authority = 'ROLE_ADMIN' AND other.password <> u.password));
