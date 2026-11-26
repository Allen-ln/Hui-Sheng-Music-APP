-- 由 tools/make_demo_audio.py 生成，请勿手改；重跑脚本会整体覆盖。
-- 曲目数与评分等运营字段会在 tracks.sql 末尾按实际曲目回写。

INSERT INTO album (id, title, artist, genre, cover_grad, release_date, track_count,
                   play_count, avg_rating, rating_count, status, created_at) VALUES
(1, '夜间飞行', '陈默', 'ROCK', 'linear-gradient(135deg,#667eea,#764ba2)', '2025-09-12', 3, 286000, 4.6, 1284, 'ON', '2025-09-12 10:00:00'),
(2, '潮汐', '林间雾', 'FOLK', 'linear-gradient(135deg,#4facfe,#00f2fe)', '2026-01-08', 3, 154000, 4.4, 862, 'ON', '2026-01-08 10:00:00'),
(3, '城市漫游', '苏缓慢', 'POP', 'linear-gradient(135deg,#f093fb,#f5576c)', '2026-03-21', 3, 412000, 4.2, 2031, 'ON', '2026-03-21 10:00:00'),
(4, '荒原', '陈默', 'ROCK', 'linear-gradient(135deg,#fa709a,#fee140)', '2024-06-15', 3, 98000, 4.7, 645, 'ON', '2024-06-15 10:00:00'),
(5, '海底两万里', '周野', 'ELEC', 'linear-gradient(135deg,#30cfd0,#330867)', '2026-05-02', 3, 203000, 4.1, 978, 'ON', '2026-05-02 10:00:00'),
(6, '旧信', '林间雾', 'FOLK', 'linear-gradient(135deg,#a18cd1,#fbc2eb)', '2025-04-19', 3, 76000, 4.5, 412, 'OFF', '2025-04-19 10:00:00'),
(7, '午夜电台', '夏至', 'JAZZ', 'linear-gradient(135deg,#f6d365,#fda085)', '2026-07-30', 3, 121000, 4.3, 538, 'ON', '2026-07-30 10:00:00'),
(8, '山海', '苏缓慢', 'POP', 'linear-gradient(135deg,#ec4141,#a78bfa)', '2026-09-05', 3, 187000, 4.0, 903, 'ON', '2026-09-05 10:00:00'),
(9, '青玉案', '沈砚', 'GUOFENG', 'linear-gradient(135deg,#1f4037,#99f2c8)', '2026-02-14', 3, 168000, 4.8, 1123, 'ON', '2026-02-14 10:00:00'),
(10, '洛水谣', '沈砚', 'GUOFENG', 'linear-gradient(135deg,#2b5876,#4e4376)', '2026-04-06', 3, 143000, 4.7, 890, 'ON', '2026-04-06 10:00:00'),
(11, '长门怨', '柳三变', 'GUOFENG', 'linear-gradient(135deg,#5f2c82,#49a09d)', '2025-12-20', 3, 96000, 4.5, 534, 'ON', '2025-12-20 10:00:00'),
(12, '山河故人', '江照白', 'GUOFENG', 'linear-gradient(135deg,#603813,#b29f94)', '2026-06-18', 3, 210000, 4.6, 1408, 'ON', '2026-06-18 10:00:00')
ON DUPLICATE KEY UPDATE
  title = VALUES(title), artist = VALUES(artist), genre = VALUES(genre),
  cover_grad = VALUES(cover_grad), release_date = VALUES(release_date),
  play_count = VALUES(play_count), avg_rating = VALUES(avg_rating),
  rating_count = VALUES(rating_count), status = VALUES(status);
