# GitHub Actions (grátis)

O ficheiro `.github/workflows/android.yml` está no projeto local. Se o `git push` falhar por falta de scope `workflow`:

1. No GitHub: **Actions → New workflow → set up a workflow yourself**
2. Cola o conteúdo de `.github/workflows/android.yml` do repositório
3. Commit na interface web

Ou no PC, com token/PAT com scope `workflow`:

```bash
git add .github/workflows/android.yml
git push
```

O workflow apenas corre `./gradlew assembleDebug testDebugUnitTest` — sem segredos.