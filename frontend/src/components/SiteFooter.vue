<script setup lang="ts">
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import SocialLinks from '@/components/site/SocialLinks.vue'
import { EMAIL, WHATSAPP } from '@/lib/contact'
import { t } from '@/lib/i18n'
import { LOGO } from '@/lib/sprites'
</script>

<template>
  <footer class="site-footer">
    <div class="s-ground surface" aria-hidden="true" />
    <div class="s-container grid">
      <div>
        <RouterLink to="/" class="brand"><PixelSprite :sprite="LOGO" :scale="3" /><span>Ryan <span class="s-accent">Abdaul</span></span></RouterLink>
        <p class="s-muted s-small" style="max-width: 22rem; line-height: 1.6">{{ t('Beginner-friendly programming courses. Learn by building real things, one small step at a time.') }}</p>
        <SocialLinks class="social" />
      </div>
      <nav :aria-label="t('Footer')">
        <p class="col-title">{{ t('Learn') }}</p>
        <RouterLink to="/courses">{{ t('All courses') }}</RouterLink>
        <RouterLink to="/learn">{{ t('My learning') }}</RouterLink>
        <RouterLink to="/articles">{{ t('Articles') }}</RouterLink>
        <RouterLink to="/videos">{{ t('Videos') }}</RouterLink>
        <RouterLink to="/events">{{ t('Events') }}</RouterLink>
      </nav>
      <nav :aria-label="t('About')">
        <p class="col-title">{{ t('About') }}</p>
        <RouterLink to="/about">{{ t('About Ryan') }}</RouterLink>
        <RouterLink to="/services">{{ t('Services') }}</RouterLink>
        <RouterLink to="/about#experience">{{ t('Experience') }}</RouterLink>
        <RouterLink to="/about#projects">{{ t('Projects') }}</RouterLink>
      </nav>
      <div>
        <p class="col-title">{{ t('Contact') }}</p>
        <a :href="`mailto:${EMAIL}`">{{ EMAIL }}</a>
        <a :href="WHATSAPP.url" target="_blank" rel="noopener">WhatsApp {{ WHATSAPP.label }}</a>
      </div>
    </div>
    <div class="s-container bottom s-small s-muted">
      <span>© {{ new Date().getFullYear() }} Ryan Abdaul</span>
    </div>
  </footer>
</template>

<style scoped>
.site-footer { margin-top: 5rem; background: var(--color-well); }
.surface { height: 48px; border-bottom: 4px solid var(--color-line); }
.grid { display: grid; gap: 2.25rem; grid-template-columns: 1.6fr repeat(3, 1fr); padding-top: 3rem; }
@media (max-width: 760px) { .grid { grid-template-columns: 1fr 1fr; } .grid > :first-child, .grid > :last-child { grid-column: 1 / -1; } }
.brand { display: inline-flex; align-items: center; gap: .8rem; margin-bottom: .9rem; color: inherit; text-decoration: none; font-family: var(--font-pixel); font-weight: 700; font-size: 1.75rem; line-height: 1; }
nav, .grid > div:last-child { display: grid; align-content: start; justify-items: start; gap: .6rem; }
.grid :is(nav, div:last-child) > a { color: var(--color-muted-ink); text-decoration: none; font-size: .95rem; overflow-wrap: anywhere; }
.grid :is(nav, div:last-child) > a:hover { color: var(--color-gold); text-decoration: underline; text-decoration-thickness: 2px; text-underline-offset: 4px; }
.social { margin-top: 1.5rem; }
.col-title { margin: 0 0 .2rem; font-family: var(--font-pixel); font-weight: 700; font-size: 1.5rem; line-height: 1; }
.bottom { margin-top: 2.5rem; padding-block: 1.25rem; border-top: 4px solid var(--color-line); }
</style>
