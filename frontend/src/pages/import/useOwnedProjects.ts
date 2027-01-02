import { useEffect, useState } from 'react';
import { api } from '@/api/api.ts';
import type { ProjectDetailsResponse } from '@/api/dto/filesystem.ts';

interface OwnedProjects {
    projects: ProjectDetailsResponse[];
    loadFailed: boolean;
}

export function useOwnedProjects(userId: string | undefined): OwnedProjects {
    const [projects, setProjects] = useState<ProjectDetailsResponse[]>([]);
    const [loadFailed, setLoadFailed] = useState(false);

    useEffect(() => {
        if (!userId) return;
        api.get<ProjectDetailsResponse[]>('/api/project/')
            .then((all) => setProjects(all.filter((project) => project.owner?.userId === userId)))
            .catch(() => setLoadFailed(true));
    }, [userId]);

    return { projects, loadFailed };
}
