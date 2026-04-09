import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { medicineService } from '../services/medicineService';
import type { Medicine } from '../types';

export const useMedicines = () => {
  return useQuery({
    queryKey: ['medicines'],
    queryFn: medicineService.getAll,
  });
};

export const useMedicine = (id: string) => {
  return useQuery({
    queryKey: ['medicines', id],
    queryFn: () => medicineService.getById(id),
    enabled: !!id,
  });
};

export const useCreateMedicine = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: Omit<Medicine, 'id'>) => medicineService.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['medicines'] });
    },
  });
};

export const useUpdateMedicine = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: Partial<Medicine> }) => 
      medicineService.update(id, data),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ['medicines'] });
      queryClient.invalidateQueries({ queryKey: ['medicines', variables.id] });
    },
  });
};

export const useDeleteMedicine = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => medicineService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['medicines'] });
    },
  });
};
