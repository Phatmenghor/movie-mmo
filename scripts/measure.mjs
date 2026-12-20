import assert from 'node:assert/strict';
process.loadEnvFile('.env');
const base = 'http://localhost:' + (process.env.FRONTEND_PORT || 3300);
const paths = ['/', '/api/v1/movies/home', '/api/v1/movies','/api/v1/movies?q=movie','/api/v1/genres'];
const home = await fetch(base + '/api/v1/movies/home');
assert.equal(home.status, 200);
const { data } = await home.json();
const poster = data.latest.find(movie => movie.poster?.startsWith('/media/'))?.poster;
if (poster) paths.push(poster);
for (const path of paths) {
  const samples = [];
  for (let i=0; i<11; i++) {
    const start = performance.now();
    const res = await fetch(base + path, {redirect:'error'});
    assert.equal(res.status,200);
    const bytes = await res.arrayBuffer();
    if (i) samples.push(performance.now() - start);
    if (path.startsWith('/api/')) assert.doesNotMatch(Buffer.from(bytes).toString(), /data:image|;base64,/);
    if (path.startsWith('/media/')) assert.match(res.headers.get('cache-control'), /immutable/);
  }
  samples.sort((a,b) => a-b);
  console.log(path.startsWith('/media/') ? 'image' : path, 'median ms', ((samples[4]+samples[5])/2).toFixed(2));
}
