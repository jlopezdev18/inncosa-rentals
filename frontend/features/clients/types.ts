export type Client = {
  id: string;
  name: string;
  identityNumber: string;
  phone: string;
  address: string | null;
  rtn: string | null;
  email: string | null;
  notes: string | null;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
};

export type ClientRequest = Pick<Client, 'name' | 'identityNumber' | 'phone' | 'address' | 'rtn' | 'email' | 'notes'>;
