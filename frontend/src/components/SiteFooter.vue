<script setup lang="ts">
import logo from '@/assets/logo-160.webp'
</script>

<template>
  <footer class="site-footer">
    <div class="s-container grid">
      <div>
        <RouterLink to="/" class="brand"><img :src="logo" alt="" width="40" height="40" loading="lazy" />BashMobarmeg <span class="s-accent">Academy</span></RouterLink>
        <p class="s-muted s-small" style="max-width: 22rem; line-height: 1.6">Beginner-friendly programming courses. Learn by building real things, one small step at a time.</p>
      </div>
      <nav aria-label="Footer">
        <p class="s-kicker">Learn</p>
        <RouterLink to="/courses">All courses</RouterLink>
        <RouterLink to="/learn">My learning</RouterLink>
        <RouterLink to="/articles">Articles</RouterLink>
      </nav>
      <nav aria-label="About">
        <p class="s-kicker">About</p>
        <RouterLink to="/about">About Ryan</RouterLink>
        <RouterLink to="/about#experience">Experience</RouterLink>
        <RouterLink to="/about#projects">Projects</RouterLink>
      </nav>
      <div>
        <p class="s-kicker">Contact</p>
        <a href="mailto:ryanabdaul@gmail.com">ryanabdaul@gmail.com</a>
        <a href="https://wa.me/201040828330" target="_blank" rel="noopener">WhatsApp +20 104 082 8330</a>
      </div>
    </div>
    <div class="s-container bottom s-small s-muted">
      <span>© {{ new Date().getFullYear() }} BashMobarmeg Academy</span>
      <span>Made with curiosity <span class="s-accent">✦</span></span>
    </div>
  </footer>
</template>

<style scoped>
.site-footer { margin-top: 4rem; border-top: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); padding-top: 3rem; }
.grid { display: grid; gap: 2rem; grid-template-columns: 1.6fr repeat(3, 1fr); }
@media (max-width: 760px) { .grid { grid-template-columns: 1fr 1fr; } .grid > :first-child { grid-column: 1 / -1; } }
.brand { display: inline-flex; align-items: center; gap: .6rem; color: inherit; text-decoration: none; font-family: var(--font-serif); font-weight: 700; font-size: 1.2rem; }
.brand img { border-radius: .7rem; }
nav, .grid > div:last-child { display: grid; align-content: start; gap: .55rem; }
.grid a:not(.brand) { color: var(--color-muted-ink); text-decoration: none; font-size: .92rem; }
.grid a:not(.brand):hover { color: var(--color-accent); }
.s-kicker { margin-bottom: .3rem; }
.bottom { display: flex; flex-wrap: wrap; justify-content: space-between; gap: .5rem; margin-top: 2.5rem; padding-block: 1.25rem; border-top: 1px solid color-mix(in srgb, var(--color-ink) 7%, transparent); }
</style>
