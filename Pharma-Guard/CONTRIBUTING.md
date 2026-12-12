# Contributing to PharmaGuard AI

Thank you for considering a contribution. This project handles safety-critical workflows, so changes must be careful, documented, and tested.

## Ground rules

- Do not include real patient, product, or confidential data.
- Do not commit secrets, tokens, or credentials.
- Keep AI features advisory and clearly disclaimed.
- Preserve RBAC and audit behavior.
- Document implemented vs planned capabilities honestly.

## Workflow

1. Fork the repository or create a feature branch.
2. Make focused changes with tests where applicable.
3. Run validation:
   - backend: `./mvnw test`
   - frontend: `npm run build`
   - AI: `python -m pytest -q`
4. Update documentation (`docs/`, README, CHANGELOG).
5. Open a pull request describing scope, risks, and testing.

## Commit guidance

- Use clear, scoped messages (for example `fix: correct case status transition`).
- Keep unrelated changes separate.
- Reference issues where relevant.

## Code style

- Backend: follow existing package/layer conventions and Java formatting.
- Frontend: TypeScript, existing component/theme patterns, no unnecessary dependencies.
- AI: typed schemas, reproducible training, clear model metadata.

## Security

Report vulnerabilities privately per [SECURITY.md](SECURITY.md). Do not open public issues for sensitive findings.

## License

By contributing, you agree your contributions are licensed under the project MIT License.
